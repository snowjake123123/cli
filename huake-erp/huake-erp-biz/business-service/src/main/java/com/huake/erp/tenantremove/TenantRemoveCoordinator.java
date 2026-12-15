package com.huake.erp.tenantremove;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.file.util.MinIoUtil;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.tenantremove.core.TenantRemoveProgress;
import com.huake.erp.tenantremove.core.TenantRemoveRequest;
import com.huake.erp.tenantremove.core.TenantRemoveResource;
import com.huake.erp.tenantremove.core.TenantRemoveResourcePage;
import com.huake.erp.tenantremove.core.TenantRemoveSqlRetry;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * ERP 持久化租户清理协调器，依次推进登录撤销、资源分页清理、物理删除及残留复核。
 *
 * @author sunxk
 * @since 2026-11-05
 */
@Service
@EnableScheduling
@ConditionalOnProperty(name = "tenant.remove.enabled", havingValue = "true")
public class TenantRemoveCoordinator {

    /**
     * ERP 最后删除，组织范围始终取任务开始时的快照。
     */
    private static final List<String> SERVICES = List.of("chat", "mail", "risk", "wms", "erp");
    /**
     * 各资源由对应服务执行，仓储附件使用 ERP 共享关联，随五库删除阶段处理。
     */
    private static final List<String> RESOURCE_SERVICES = List.of("chat", "mail", "risk", "erp");
    /**
     * 数据库删除前分页清理外部资源的阶段进度。
     */
    private static final int RESOURCE_WAIT_PERCENTAGE = 30;
    /**
     * 显式查询控制字段，迁移缺列时尽早报错。
     */
    private static final String JOB_COLUMNS = "task_id,tenant_id,operator_id,org_ids,state,phase,service_index,"
            + "percentage,message,revision,freeze_requested_at,quiesced_at,resources_ready_at,cleanup_ready_at,execution_mode,resource_cursor";
    /**
     * ERP 控制库，不跨库删除其他服务的业务表。
     */
    private final JdbcTemplate jdbc;
    /**
     * 调度锁与数据库 revision 共同拒绝失去锁之后的过期结果。
     */
    private final RedissonClient redisson;
    /**
     * Manager 使用固定 ERP 地址，业务服务沿用现有注册中心。
     */
    private final DiscoveryClient discovery;
    /**
     * 本地调用保留 Worker 事务代理，避免 HTTP 请求自身。
     */
    private final TenantRemoveWorker local;
    /**
     * 租户引用与任务完成在独立事务 Bean 中原子提交。
     */
    private final TenantRemoveTaskStore taskStore;
    /**
     * 删除前撤销目标租户的全部登录会话，失败时保持禁用且不开始业务删除。
     */
    private final TenantRemoveLoginService logins;
    /**
     * 复用租户初始化的索引命名及 ERP 当前 ES 连接。
     */
    private final ElasticSearchUtils elasticSearchUtils;
    /**
     * 内部 RPC 使用有限连接与读取超时。
     */
    private final RestTemplate http;
    /**
     * ERP 与内部执行器之间的命令凭证。
     */
    private final String secret;

    /**
     * 复用现有调度、连接和服务发现，不创建额外后台线程池。
     */
    public TenantRemoveCoordinator(JdbcTemplate jdbc, RedissonClient redisson, DiscoveryClient discovery,
                                   TenantRemoveWorker local, TenantRemoveTaskStore taskStore,
                                   TenantRemoveLoginService logins, ElasticSearchUtils elasticSearchUtils,
                                   @Value("${tenant.remove.secret:}") String secret) {
        this.jdbc = jdbc;
        this.redisson = redisson;
        this.discovery = discovery;
        this.local = local;
        this.taskStore = taskStore;
        this.logins = logins;
        this.elasticSearchUtils = elasticSearchUtils;
        this.secret = secret;
        jdbc.queryForList("SELECT execution_mode,resource_cursor FROM sys_tenant_remove_job LIMIT 0");
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(30000);
        this.http = new RestTemplate(factory);
    }

    /**
     * 同事务锁定主记录、标记逻辑删除并禁用、建任务；同租户重复提交返回原任务。
     */
    @Transactional(rollbackFor = Exception.class)
    public TenantRemoveProgress start(TenantRemoveRequest request) {
        request.validate();
        List<Long> tenants = jdbc.queryForList(
                "SELECT tenant_id FROM sys_tenant WHERE tenant_id=? FOR UPDATE", Long.class, request.getTenantId());
        if (tenants.isEmpty()) {
            throw new IllegalArgumentException("目标租户不存在");
        }
        List<Map<String, Object>> existing = jdbc.queryForList(
                "SELECT " + JOB_COLUMNS + " FROM sys_tenant_remove_job WHERE tenant_id=?", request.getTenantId());
        // 原子标记删除意图，失败任务仍保持删除状态，兼容旧任务重复提交。
        jdbc.update("UPDATE sys_tenant SET delete_flag=1,is_enabled=1,update_time=CURRENT_TIMESTAMP WHERE tenant_id=?",
                request.getTenantId());
        if (!existing.isEmpty()) {
            requireStream(existing.get(0));
            return progress(existing.get(0));
        }
        // 故意包含逻辑删除组织，防止历史数据被漏掉。
        List<Long> orgs = jdbc.queryForList("SELECT org_id FROM sys_organization WHERE tenant_id=?", Long.class, request.getTenantId());
        String id = UUID.randomUUID().toString();
        jdbc.update("UPDATE sys_account a SET last_tenant_id=NULL WHERE last_tenant_id=? AND EXISTS"
                        + "(SELECT 1 FROM sys_user u WHERE u.account_id=a.account_id AND u.tenant_id<>?)",
                request.getTenantId(), request.getTenantId());
        jdbc.update("INSERT INTO sys_tenant_remove_job(task_id,tenant_id,operator_id,org_ids,state,execution_mode)"
                        + " VALUES(?,?,?,?,'RUNNING','STREAM')", id, request.getTenantId(), request.getOperatorId(),
                orgs.stream().distinct().sorted().map(String::valueOf).collect(Collectors.joining(",")));
        return status(id, request.getTenantId());
    }

    /**
     * 按租户可找回请求丢失的任务；没有任务时返回明确状态而非网络异常。
     */
    public TenantRemoveProgress status(String taskId, Long tenantId) {
        requireDeleted(tenantId);
        List<Map<String, Object>> jobs = taskId == null || taskId.isBlank()
                ? jdbc.queryForList("SELECT " + JOB_COLUMNS + " FROM sys_tenant_remove_job WHERE tenant_id=?", tenantId)
                : jdbc.queryForList("SELECT " + JOB_COLUMNS + " FROM sys_tenant_remove_job WHERE task_id=? AND tenant_id=?", taskId, tenantId);
        if (!jobs.isEmpty()) {
            return progress(jobs.get(0));
        }
        TenantRemoveProgress result = new TenantRemoveProgress();
        result.setTenantId(String.valueOf(tenantId));
        result.setStatus("NOT_FOUND");
        result.setStage("NOT_FOUND");
        return result;
    }

    /**
     * 重试原断点；ERP 尚未开始删除时可补入新增表，先补做资源清理，保留原任务及登录屏障。
     */
    public TenantRemoveProgress retry(TenantRemoveRequest request) {
        request.validate();
        requireDeleted(request.getTenantId());
        RLock lock = redisson.getLock("tenant:remove:job:" + request.getTaskId());
        if (!lock.tryLock()) {
            throw new IllegalStateException("原清理任务正在处理，请稍后刷新进度");
        }
        try {
            Map<String, Object> job = job(request.getTaskId(), request.getTenantId());
            requireStream(job);
            if ("FAILED".equals(job.get("state")) && ((Number) job.get("phase")).intValue() == 2
                    && ((Number) job.get("service_index")).intValue() == SERVICES.indexOf("erp")) {
                TenantRemoveRequest authoritative = request(job);
                TenantRemoveProgress result = TenantRemoveSqlRetry.execute(() -> local.refreshBeforeDelete(
                        authoritative, ((Number) job.get("revision")).longValue()));
                if ("READY".equals(result.getStatus())) {
                    // 全局保持 FAILED，资源补清理成功后才恢复调度；失败时下次仍重做，不直接删库。
                    cleanupResources("erp", authoritative);
                }
            }
            if (!lock.isHeldByCurrentThread()) {
                throw new IllegalStateException("已失去原清理任务调度锁，请重新查询进度");
            }
            jdbc.update("UPDATE sys_tenant_remove_job SET state='RUNNING',message=NULL,revision=revision+1,"
                            + "updated_at=CURRENT_TIMESTAMP(6) WHERE task_id=? AND tenant_id=? AND state='FAILED' AND revision=?",
                    request.getTaskId(), request.getTenantId(), job.get("revision"));
            return status(request.getTaskId(), request.getTenantId());
        } catch (SQLException exception) {
            throw new IllegalStateException("更新原租户清理计划失败，请检查数据库后重试", exception);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 进度查询与继续清理仅面向已逻辑删除租户，内部接口也执行状态校验。
     */
    private void requireDeleted(Long tenantId) {
        List<Integer> flags = jdbc.queryForList("SELECT delete_flag FROM sys_tenant WHERE tenant_id=?",
                Integer.class, tenantId);
        if (flags.isEmpty()) {
            throw new IllegalArgumentException("目标租户不存在");
        }
        if (!Integer.valueOf(1).equals(flags.get(0))) {
            throw new IllegalStateException("该租户尚未删除，无法查看删除进度");
        }
    }

    /**
     * 旧资源定位依赖已删除的业务行，不能通过重设阶段自动接管。
     */
    private static void requireStream(Map<String, Object> job) {
        if (!"SUCCEEDED".equals(job.get("state")) && !"STREAM".equals(job.get("execution_mode"))) {
            throw new IllegalStateException("旧版快照任务不能使用无快照协议继续，请先用旧版完成原任务");
        }
    }

    /**
     * 每轮推进一个批次或在线索引清理；旧 revision 不能覆盖新状态。
     */
    @Scheduled(fixedDelayString = "${tenant.remove.poll-delay-ms:1000}")
    public void runPending() {
        List<String> jobs = jdbc.queryForList(
                "SELECT task_id FROM sys_tenant_remove_job WHERE state IN('RUNNING','WAITING_LOGIN','WAITING_QUIESCENCE',"
                        + "'WAITING_RESOURCES','WAITING_STORAGE')"
                        + " ORDER BY updated_at LIMIT 10", String.class);
        for (String id : jobs) {
            RLock lock = redisson.getLock("tenant:remove:job:" + id);
            if (!lock.tryLock()) {
                continue;
            }
            Map<String, Object> job = null;
            try {
                job = job(id, null);
                requireStream(job);
                if (Set.of("WAITING_LOGIN", "WAITING_QUIESCENCE").contains(job.get("state"))) {
                    // 完成当前协议的登录撤销并固化屏障，失败时保留原任务断点。
                    logins.revoke(((Number) job.get("tenant_id")).longValue());
                    taskStore.confirmLoginBlocked(request(job), ((Number) job.get("revision")).longValue());
                } else if (Set.of("RUNNING", "WAITING_RESOURCES", "WAITING_STORAGE").contains(job.get("state"))) {
                    advance(job);
                }
            } catch (Exception exception) {
                if (job != null) {
                    String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
                    jdbc.update("UPDATE sys_tenant_remove_job SET state='FAILED',message=?,revision=revision+1,"
                                    + "updated_at=CURRENT_TIMESTAMP(6) WHERE task_id=? AND state=? AND revision=?",
                            message.substring(0, Math.min(2000, message.length())), id, job.get("state"), job.get("revision"));
                }
            } finally {
                if (lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        }
    }

    /**
     * 五库按表计划推进，资源游标逐页提交，资源回收后才开始删除。
     */
    private void advance(Map<String, Object> job) throws SQLException {
        TenantRemoveRequest request = request(job);
        int phase = ((Number) job.get("phase")).intValue();
        int index = ((Number) job.get("service_index")).intValue();
        if (phase == 1 && job.get("quiesced_at") == null) {
            // 会话撤销失败后重试仍先回到撤销阶段，不能带空屏障直接确认清理计划。
            checkpoint(job, phase, index, ((Number) job.get("percentage")).intValue(), "WAITING_LOGIN", null);
            return;
        }
        if (phase == 6) {
            taskStore.complete(request, ((Number) job.get("revision")).longValue());
            return;
        }
        if (phase == 4) {
            request.validate();
            long started = System.nanoTime();
            // 每轮最多处理 20 页且页间检查时间预算，避免大租户每页固定等待一次调度。
            for (int pages = 0; pages < 20; pages++) {
                if (!redisson.getLock("tenant:remove:job:" + request.getTaskId()).isHeldByCurrentThread()) {
                    return;
                }
                request.setCursor((String) job.get("resource_cursor"));
                TenantRemoveResourcePage page = cleanupResources(RESOURCE_SERVICES.get(index), request);
                int next = page.hasMore() ? index : index + 1;
                boolean done = next == RESOURCE_SERVICES.size();
                if (!checkpoint(job, done ? 2 : phase, done ? 0 : next, RESOURCE_WAIT_PERCENTAGE, "RUNNING",
                        page.hasMore() ? page.nextCursor() : null) || done || System.nanoTime() - started >= 2_000_000_000L) {
                    return;
                }
                job = job(request.getTaskId(), null);
                if (!"RUNNING".equals(job.get("state")) || ((Number) job.get("phase")).intValue() != 4) {
                    return;
                }
                index = ((Number) job.get("service_index")).intValue();
            }
            return;
        }
        String[] actions = {"prepare", "ready", "delete", "verify", "resources", "finish"};
        TenantRemoveProgress result = call(SERVICES.get(index), actions[phase], request);
        if (!request.getTaskId().equals(result.getTaskId())
                || !String.valueOf(request.getTenantId()).equals(result.getTenantId())) {
            throw new IllegalStateException("清理执行器返回的任务或租户范围不一致");
        }
        Set<String> states = switch (phase) {
            case 0, 1 -> Set.of("PREPARING", "READY");
            case 2 -> Set.of("DELETING", "DATABASE_DONE");
            case 3 -> Set.of("DATABASE_DONE", "VERIFIED");
            case 5 -> Set.of("DATABASE_DONE", "VERIFIED", "SUCCEEDED");
            default -> throw new IllegalStateException("租户清理任务阶段无效");
        };
        if (!states.contains(result.getStatus())) {
            throw new IllegalStateException("清理执行器返回了不符合当前阶段的状态：" + result.getStatus());
        }
        boolean complete = phase == 0 || phase == 1 && "READY".equals(result.getStatus())
                || phase == 2 && "DATABASE_DONE".equals(result.getStatus())
                || phase == 3 && "VERIFIED".equals(result.getStatus())
                || phase == 5 && "SUCCEEDED".equals(result.getStatus());
        int percentage = switch (phase) {
            case 0 -> index * 2;
            case 1 -> 10 + (index * 20 + Math.min(45, result.getPercentage()) * 20 / 45) / 5;
            case 2 -> 30 + (index * 50 + Math.max(0, result.getPercentage() - 45) * 50 / 45) / 5;
            case 3 -> 80 + index * 2;
            default -> 95 + index;
        };
        if (complete && phase == 3 && index == SERVICES.size() - 1) {
            // 库表删除后再次清除 ERP 命名空间与在线索引，仍使用任务中的组织范围。
            cleanupResources("erp", request);
        }
        if (complete && ++index == SERVICES.size()) {
            phase = switch (phase) {
                case 1 -> 4;
                case 3 -> 5;
                default -> phase + 1;
            };
            index = 0;
        }
        if (phase == 6) {
            taskStore.complete(request, ((Number) job.get("revision")).longValue());
        } else {
            String state = phase == 1 && job.get("quiesced_at") == null ? "WAITING_LOGIN" : "RUNNING";
            checkpoint(job, phase, index, Math.min(99, percentage), state, null);
        }
    }

    /**
     * 持久化阶段断点，记录首次进入资源阶段的时间。
     */
    private boolean checkpoint(Map<String, Object> job, int phase, int index, int percentage, String state, String cursor) {
        int stagePercentage = phase == 4 ? RESOURCE_WAIT_PERCENTAGE : percentage;
        return jdbc.update("UPDATE sys_tenant_remove_job SET phase=?,service_index=?,percentage=GREATEST(percentage,?),state=?,"
                        + "freeze_requested_at=IF(?='WAITING_LOGIN',COALESCE(freeze_requested_at,CURRENT_TIMESTAMP(6)),freeze_requested_at),"
                        + "resources_ready_at=IF(?=4,COALESCE(resources_ready_at,CURRENT_TIMESTAMP(6)),resources_ready_at),"
                        + "resource_cursor=?,revision=revision+1,updated_at=CURRENT_TIMESTAMP(6) WHERE task_id=? AND state=? AND revision=?",
                phase, index, stagePercentage, state, state, phase, cursor, job.get("task_id"), job.get("state"), job.get("revision")) == 1;
    }

    /**
     * 直接调用各服务清理已确认归属的资源，每页成功后才推进持久化游标。
     */
    private TenantRemoveResourcePage cleanupResources(String service, TenantRemoveRequest request) {
        if ("erp".equals(service)) {
            logins.cleanup(request.getTenantId());
            for (Long orgId : request.getOrgIds()) {
                elasticSearchUtils.deleteCrmIndex(orgId);
            }
            return new TenantRemoveResourcePage(List.of(), null, false);
        }
        TenantRemoveResourcePage page = remote(service, "cleanup", request).toJavaObject(TenantRemoveResourcePage.class);
        if ("mail".equals(service)) {
            deleteMailObjects(request.getTenantId(), page.resources());
        }
        if (page.hasMore() && (page.nextCursor() == null || page.nextCursor().equals(request.getCursor()))) {
            throw new IllegalStateException("资源清理服务返回了无效游标：" + service);
        }
        return page;
    }

    /**
     * 邮件正文使用 ERP 文件存储，按本批查询得到的具体租户路径删除。
     */
    private void deleteMailObjects(Long tenantId, List<TenantRemoveResource> resources) {
        for (TenantRemoveResource resource : resources) {
            boolean content = "mail_content".equals(resource.table());
            if (!"mail".equals(resource.service()) || !content && !"mail_sync_process".equals(resource.table())) {
                throw new IllegalStateException("邮件资源清理服务返回了无效对象类型");
            }
            String path = resource.properties().get(content ? "oss_path" : "oss_key");
            if (path == null || path.isBlank()) {
                continue;
            }
            String suffix = content ? "[0-9]+/content/[0-9]+\\.html(\\.gz)?" : "[a-zA-Z0-9/_-]+\\.eml(\\.gz)?";
            if (!path.matches(tenantId + "/[0-9]+/MAIL/" + suffix)) {
                throw new IllegalStateException("邮件存储路径无法确认归属，数据表：" + resource.table());
            }
            try {
                if (FileConstant.FILE_OSS.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
                    OssUtil.deleteTenantObject(path);
                } else if (FileConstant.FILE_MINIO.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
                    MinIoUtil.deleteTenantObject(path);
                } else {
                    throw new IllegalStateException("文件存储类型配置无效");
                }
            } catch (Exception exception) {
                throw new IllegalStateException("删除租户邮件对象失败，请检查文件存储后继续原任务", exception);
            }
        }
    }

    /**
     * 资源执行器读取权威归属范围；不接受外部传入的组织清单。
     */
    public TenantRemoveScopeRespVo scope(TenantRemoveRequest supplied) {
        Map<String, Object> job = job(supplied.getTaskId(), supplied.getTenantId());
        return new TenantRemoveScopeRespVo(request(job), progress(job), timestamp(job, "freeze_requested_at"),
                timestamp(job, "resources_ready_at"), timestamp(job, "cleanup_ready_at"));
    }

    /**
     * 资源清单只在删除前回收阶段开放，ERP 本地读取同样保留事务代理。
     */
    public TenantRemoveResourcePage resources(String service, TenantRemoveRequest supplied) throws SQLException {
        if (!SERVICES.contains(service)) {
            throw new IllegalArgumentException("无法识别指定的租户清理服务");
        }
        Map<String, Object> job = job(supplied.getTaskId(), supplied.getTenantId());
        if (((Number) job.get("phase")).intValue() != 4) {
            throw new IllegalStateException("当前任务尚未进入删除前资源清理阶段");
        }
        TenantRemoveRequest request = request(job);
        request.setCursor(supplied.getCursor());
        return "erp".equals(service) ? local.resources(request)
                : remote(service, "resources", request).toJavaObject(TenantRemoveResourcePage.class);
    }

    /**
     * 每次 RPC 对应一个可重试短事务。
     */
    private TenantRemoveProgress call(String service, String action, TenantRemoveRequest request) throws SQLException {
        return "erp".equals(service) ? TenantRemoveSqlRetry.execute(() -> local.execute(action, request))
                : remote(service, action, request).toJavaObject(TenantRemoveProgress.class);
    }

    /**
     * 目标地址只来自注册中心，调用者不能注入任意 URL。
     */
    private JSONObject remote(String service, String action, TenantRemoveRequest request) {
        String serviceId = switch (service) {
            case "chat" -> "jh-chat-biz";
            case "mail" -> "jh-mail-biz";
            case "risk" -> "jh-risk-biz";
            case "wms" -> "jh-wms-biz";
            default -> throw new IllegalArgumentException("无法识别指定的远程服务");
        };
        List<ServiceInstance> instances = discovery.getInstances(serviceId);
        if (instances == null || instances.isEmpty()) {
            throw new IllegalStateException("所需的租户清理服务不可用：" + serviceId);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8));
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("X-Tenant-Remove-Key", secret);
        HttpEntity<String> body = new HttpEntity<>(JSON.toJSONString(request), headers);
        JSONObject data = remote(instances.get(0), action, body);
        if ("mail".equals(service) && "cleanup".equals(action)) {
            // 邮箱监听和连接池驻留在各实例，使用同一页账号清理每个在线实例。
            for (ServiceInstance instance : instances.subList(1, instances.size())) {
                JSONObject other = remote(instance, action, body);
                if (!data.equals(other)) {
                    throw new IllegalStateException("邮件实例返回的资源页不一致，已停止推进游标，请检查并发写入");
                }
            }
        }
        return data;
    }

    /**
     * 每个已注册实例独立确认本次调用，沿用同一任务范围和凭证。
     */
    private JSONObject remote(ServiceInstance instance, String action, HttpEntity<String> body) {
        // 部分旧服务可返回未声明字符集的 text/plain，接收原始字节避免默认 ISO-8859-1 解码。
        byte[] responseBody = http.postForObject(instance.getUri()
                        + "/internal/tenant-remove/worker/" + action,
                body, byte[].class);
        JSONObject response = responseBody == null ? null : JSON.parseObject(responseBody);
        if (response == null || !response.getBooleanValue("success") || response.getJSONObject("data") == null) {
            // 远端 msg 可能被统一异常/国际化处理替换，优先保留经过内部凭证保护的库表诊断。
            JSONObject diagnostic = response == null ? null : response.getJSONObject("data");
            String message = diagnostic == null ? null : diagnostic.getString("message");
            if (message != null && !message.isBlank()) {
                throw new IllegalStateException(instance.getServiceId() + ": " + message);
            }
            throw new IllegalStateException(instance.getServiceId() + ": " + (response == null ? "服务响应为空" : response.getString("msg")));
        }
        return response.getJSONObject("data");
    }

    /**
     * 外部查询必须同时匹配租户与任务；调度器内部可只使用任务 ID。
     */
    private Map<String, Object> job(String id, Long tenantId) {
        return tenantId == null
                ? jdbc.queryForMap("SELECT " + JOB_COLUMNS + " FROM sys_tenant_remove_job WHERE task_id=?", id)
                : jdbc.queryForMap("SELECT " + JOB_COLUMNS + " FROM sys_tenant_remove_job WHERE task_id=? AND tenant_id=?", id, tenantId);
    }

    /**
     * 从任务重建不可变范围，避免客户端修改组织或登录撤销屏障。
     */
    private TenantRemoveRequest request(Map<String, Object> job) {
        TenantRemoveRequest request = new TenantRemoveRequest();
        request.setTaskId((String) job.get("task_id"));
        request.setTenantId(((Number) job.get("tenant_id")).longValue());
        String orgs = (String) job.get("org_ids");
        request.setOrgIds(orgs.isBlank() ? List.of() : Arrays.stream(orgs.split(",")).map(Long::valueOf).toList());
        request.setLoginBlockedAt(timestamp(job, "quiesced_at"));
        return request;
    }

    /**
     * 对受信执行器统一返回 UTC 时间，避免依赖数据库会话时区格式。
     */
    private String timestamp(Map<String, Object> job, String field) {
        Timestamp value = (Timestamp) job.get(field);
        return value == null ? null : value.toInstant().toString();
    }

    /**
     * 资源删除与最终复核完成才显示 100%，旧等待状态映射为正在处理。
     */
    private TenantRemoveProgress progress(Map<String, Object> job) {
        TenantRemoveProgress result = new TenantRemoveProgress();
        result.setTaskId((String) job.get("task_id"));
        result.setTenantId(String.valueOf(job.get("tenant_id")));
        result.setStatus((String) job.get("state"));
        result.setPercentage(((Number) job.get("percentage")).intValue());
        result.setStage(List.of("PREPARING", "PREPARING", "DELETING", "VERIFYING", "RESOURCES", "FINALIZING", "FINALIZING", "DONE")
                .get(((Number) job.get("phase")).intValue()));
        if (Set.of("WAITING_LOGIN", "WAITING_QUIESCENCE").contains(job.get("state"))) {
            result.setStatus("WAITING_LOGIN");
            result.setStage("LOGIN_REVOKING");
            result.setPendingResources(List.of("LOGIN_SESSIONS"));
        } else if ("WAITING_RESOURCES".equals(job.get("state"))) {
            // 旧等待状态由调度器接管，对调用方显示为正在处理。
            result.setStatus("RUNNING");
            result.setPercentage(RESOURCE_WAIT_PERCENTAGE);
        } else if ("WAITING_STORAGE".equals(job.get("state"))) {
            result.setStatus("RUNNING");
        }
        result.setMessage((String) job.get("message"));
        return result;
    }
}
