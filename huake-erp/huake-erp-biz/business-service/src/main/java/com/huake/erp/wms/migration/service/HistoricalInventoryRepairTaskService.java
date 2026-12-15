package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.InventoryRepairItemMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairExecutionException;
import com.huake.erp.wms.migration.model.InventoryRepairScope;
import com.huake.erp.wms.vo.req.InventoryRepairItemsPageReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairIssueRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairItemRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairModeStatRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairTaskRespVo;
import feign.codec.EncodeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;

/**
 * 库存补修持久化队列与查询；每页使用同一任务身份，远程未知先查审计。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairTaskService {

    static final String WORKER_LOCK = "wms:inventory-repair:worker";
    private final InventoryRepairTaskMapper taskMapper;
    private final InventoryRepairItemMapper itemMapper;
    private final HistoricalInventoryRepairPersistService persistService;
    private final HistoricalInventoryRepairRecoveryPersistService recoveryPersistService;
    private final HistoricalInventoryRepairRecoveryService recoveryService;
    private final MigrationWmsClient wmsClient;
    private final MigrationDigestService digestService;
    private final HistoricalInventoryRepairLocalService localRepairService;
    /**
     * 四个共享组织槽位；各实例须统一并发宽度，管理核对同步锁定全部槽位。
     */
    static final int PARALLEL_ORGANIZATIONS = 4;
    /**
     * 抢占僵尸心跳页的阈值（分钟），须与 {@code HistoricalInventoryRepairPersistService} 的过期阈值一致，
     * 否则一边刚标记过期、另一边仍允许抢占，会重复执行同一页。
     */
    private static final int STALE_HEARTBEAT_MINUTES = 15;
    private final Set<Integer> dispatchingSlots = ConcurrentHashMap.newKeySet();
    private final Map<Long, InventoryRepairTask> activeTasks = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newFixedThreadPool(PARALLEL_ORGANIZATIONS, runnable -> {
        Thread thread = new Thread(runnable, "inventory-repair-worker");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicLongArray idleUntilNanos = new AtomicLongArray(PARALLEL_ORGANIZATIONS);
    private final AtomicLong staleCheckAtNanos = new AtomicLong();
    /**
     * 与全库编排共用补修调度开关，关闭时不领取队列；变更配置后重启生效。
     */
    @Value("${wms.migration.repair.scheduler.enabled:false}")
    private boolean schedulerEnabled;

    /**
     * 持久化不可变任务后立即返回，后台执行不占用 HTTP 请求。
     *
     * @param request 类型、模式、范围及幂等键
     * @return 新建或幂等复用的任务
     */
    public InventoryRepairTaskRespVo submit(InventoryRepairSubmitReqVo request) {
        return submit(request, authorizedUser());
    }

    /**
     * 全库编排按已发现的真实范围建立子任务，不要求操作者逐个切换登录组织。
     *
     * @param request    单组织、单阶段的服务端请求
     * @param tenantId   数据所属租户
     * @param orgId      数据所属组织
     * @param operatorId 全库任务操作者
     * @return 持久化子任务
     */
    public InventoryRepairTaskRespVo submitForScope(InventoryRepairSubmitReqVo request, Long tenantId, Long orgId, Long operatorId) {
        SimpleUserInfo user = new SimpleUserInfo();
        user.setTenantId(tenantId);
        user.setOrgId(orgId);
        user.setUserId(operatorId);
        if (!JHLongUtil.isNotNullOrZero(tenantId) || !JHLongUtil.isNotNullOrZero(orgId)
                || !JHLongUtil.isNotNullOrZero(operatorId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return submit(request, user);
    }

    private InventoryRepairTaskRespVo submit(InventoryRepairSubmitReqVo request, SimpleUserInfo simpleUser) {
        normalize(request, simpleUser);
        String payload = digestService.canonicalize(request);
        String digest = digestService.digestPayload(payload);
        InventoryRepairTask existing = findRequest(simpleUser, request.getRequestKey());
        if (existing != null) {
            return reuse(existing, digest);
        }
        if (request.getMode() == 1) {
            InventoryRepairTask prior = requireTask(request.getPrecheckTaskId(), simpleUser);
            InventoryRepairSubmitReqVo previous = JSON.parseObject(prior.getScopePayload(), InventoryRepairSubmitReqVo.class);
            if (prior.getMode() != 0 || prior.getStatus() != 2 && prior.getStatus() != 3
                    || !Objects.equals(scopeDigest(request), scopeDigest(previous))) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        }
        InventoryRepairTask task = newTask(request, simpleUser, payload, digest);
        try {
            taskMapper.insert(task);
        } catch (DuplicateKeyException exception) {
            InventoryRepairTask raced = findRequest(simpleUser, request.getRequestKey());
            if (raced == null) {
                throw exception;
            }
            return reuse(raced, digest);
        }
        log.info("库存补修任务已入队，taskId={}，type={}，mode={}，orgId={}",
                task.getId(), task.getRepairType(), task.getMode(), task.getOrgId());
        // 新任务已持久化后解除退避，由已开启的下一轮调度领取，不在提交线程执行补修。
        wakeWorkers();
        return toResponse(task);
    }

    /**
     * 基于全库编排已批量读取的预检生成子任务，不在组织循环中查询数据库。
     *
     * @param request    服务端构造的单组织阶段请求
     * @param scope      主任务固化的真实租户组织
     * @param operatorId 已认证的全库操作者
     * @param prior      本组织已完成预检，预检请求时为空
     * @return 尚未持久化的任务，主键交批量插入分配
     */
    InventoryRepairTask prepareForScope(InventoryRepairSubmitReqVo request, InventoryRepairScope scope,
                                        Long operatorId, InventoryRepairTask prior) {
        SimpleUserInfo user = new SimpleUserInfo();
        user.setTenantId(scope.getTenantId());
        user.setOrgId(scope.getOrgId());
        user.setUserId(operatorId);
        if (!JHLongUtil.isNotNullOrZero(user.getTenantId()) || !JHLongUtil.isNotNullOrZero(user.getOrgId())
                || !JHLongUtil.isNotNullOrZero(operatorId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        normalize(request, user);
        if (request.getMode() == 1 && (prior == null || prior.getMode() != 0
                || prior.getStatus() != 2 && prior.getStatus() != 3
                || !Objects.equals(prior.getId(), request.getPrecheckTaskId())
                || !Objects.equals(prior.getTenantId(), user.getTenantId())
                || !Objects.equals(prior.getOrgId(), user.getOrgId())
                || !Objects.equals(scopeDigest(request), scopeDigest(JSON.parseObject(
                prior.getScopePayload(), InventoryRepairSubmitReqVo.class))))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        String payload = digestService.canonicalize(request);
        return newTask(request, user, payload, digestService.digestPayload(payload));
    }

    /**
     * 在声明式事务中批量入队有限组织窗口；幂等键与原串行任务保持一致。
     *
     * @param tasks 从固化范围及完成预检生成的新任务
     */
    @Transactional(rollbackFor = Exception.class)
    public void enqueuePrepared(List<InventoryRepairTask> tasks) {
        if (!tasks.isEmpty()) {
            taskMapper.insert(tasks);
            wakeWorkers();
            log.info("库存补修组织窗口已批量入队，tasks={}", tasks.size());
        }
    }

    private void wakeWorkers() {
        for (int slot = 0; slot < PARALLEL_ORGANIZATIONS; slot++) {
            idleUntilNanos.set(slot, 0L);
        }
    }

    /**
     * 查询当前组织内任务，待核对与业务成功明确区分。
     *
     * @param taskId 任务 ID
     * @return 持久化状态
     */
    public InventoryRepairTaskRespVo status(Long taskId) {
        InventoryRepairTaskRespVo response = toResponse(requireTask(taskId, authorizedUser()));
        if (Objects.equals(response.getRepairType(), 0)) {
            enrichIssueStats(response);
        }
        return response;
    }

    /**
     * 无参数查询最近全库任务的首批审计和总数，数据库分页避免全库明细一次装入内存。
     *
     * @return 最近全库任务前一百条对象明细及完整总数
     */
    public Page<InventoryRepairItemRespVo> latestItems() {
        authorizedUser();
        InventoryRepairTask master = taskMapper.selectOne(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getRepairType, 0).eq(InventoryRepairTask::getDeleteFlag, 0)
                .notLikeRight(InventoryRepairTask::getRequestKey, "cost-run-")
                .orderByDesc(InventoryRepairTask::getId).last("LIMIT 1"));
        if (master == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        // 主任务 ID 来自数据库 Long；稳定前缀关联各租户子任务，不套用登录组织过滤。
        String children = "SELECT id FROM wms_inventory_repair_task WHERE request_key LIKE 'global-" + master.getId() + "-%'";
        Page<InventoryRepairItem> page = itemMapper.selectPage(new Page<>(1, 100),
                new LambdaQueryWrapper<InventoryRepairItem>().inSql(InventoryRepairItem::getTaskId, children).gt(InventoryRepairItem::getTargetId, 0)
                        .orderByAsc(InventoryRepairItem::getId));
        return itemResponse(page);
    }

    /**
     * 数据库分页查询明细，先验证任务属于当前认证范围。
     *
     * @param request 任务与分页条件
     * @return 逐对象审计分页
     */
    public Page<InventoryRepairItemRespVo> items(InventoryRepairItemsPageReqVo request) {
        SimpleUserInfo simpleUser = authorizedUser();
        requireTask(request.getTaskId(), simpleUser);
        if (request.getPageNum() == null || request.getPageNum() < 1 || request.getPageSize() == null
                || request.getPageSize() < 1 || request.getPageSize() > 200) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Page<InventoryRepairItem> page = itemMapper.selectPage(new Page<>(request.getPageNum(), request.getPageSize()),
                new LambdaQueryWrapper<InventoryRepairItem>().eq(InventoryRepairItem::getTaskId, request.getTaskId())
                        .eq(InventoryRepairItem::getTenantId, simpleUser.getTenantId())
                        .eq(InventoryRepairItem::getOrgId, simpleUser.getOrgId()).gt(InventoryRepairItem::getTargetId, 0)
                        .eq(request.getStatus() != null, InventoryRepairItem::getStatus, request.getStatus())
                        .orderByAsc(InventoryRepairItem::getId));
        return itemResponse(page);
    }

    /**
     * 经原根组织认证后读取全局子任务明细，复用数据库分页和既有对象转换。
     *
     * @param masterId 原全局根
     * @param request 明细分页条件
     * @return 对象审计页
     */
    public Page<InventoryRepairItemRespVo> itemsForMaster(Long masterId, InventoryRepairItemsPageReqVo request) {
        InventoryRepairTask root = requireTask(masterId, authorizedUser());
        if (!Objects.equals(root.getRepairType(), 0) || request.getPageNum() == null || request.getPageNum() < 1
                || request.getPageSize() == null || request.getPageSize() < 1 || request.getPageSize() > 200) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        String children = "SELECT id FROM wms_inventory_repair_task WHERE request_key LIKE 'global-" + root.getId() + "-%'";
        return itemResponse(itemMapper.selectPage(new Page<>(request.getPageNum(), request.getPageSize()),
                new LambdaQueryWrapper<InventoryRepairItem>().inSql(InventoryRepairItem::getTaskId, children)
                        .gt(InventoryRepairItem::getTargetId, 0).orderByAsc(InventoryRepairItem::getId)));
    }

    private Page<InventoryRepairItemRespVo> itemResponse(Page<InventoryRepairItem> page) {
        Page<InventoryRepairItemRespVo> response = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        response.setRecords(page.getRecords().stream().map(row -> {
            InventoryRepairItemRespVo item = new InventoryRepairItemRespVo();
            BeanUtils.copyProperties(row, item);
            item.setIssues(issues(row));
            return item;
        }).toList());
        return response;
    }

    /**
     * 仅公开查询时装载分类和去重总数，不改变原任务兼容计数，也不影响调度。
     *
     * @param response 已确认主任务的查询响应
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public void enrichIssueStats(InventoryRepairTaskRespVo response) {
        response.setPendingTasks(taskMapper.selectPendingTasks(response.getId()));
        response.setDiagnosticsComplete((Objects.equals(response.getStatus(), 2) || Objects.equals(response.getStatus(), 3))
                && response.getPendingTasks().isEmpty());
        response.setReasonStats(itemMapper.selectReasonStats(response.getId()));
        response.setPreviewBlockedObjectCount(0L);
        response.setExecutionBlockedObjectCount(0L);
        response.setPreviewFailedObjectCount(0L);
        response.setExecutionFailedObjectCount(0L);
        for (InventoryRepairModeStatRespVo stats : itemMapper.selectModeStats(response.getId())) {
            if (stats.getIncompleteTaskCount() == null || stats.getIncompleteTaskCount() > 0
                    || !Objects.equals(stats.getScannedObjectCount(), stats.getSummarizedObjectCount())) {
                response.setDiagnosticsComplete(false);
            }
            if (Objects.equals(stats.getMode(), 0)) {
                response.setPreviewBlockedObjectCount(stats.getBlockedObjectCount());
                response.setPreviewFailedObjectCount(stats.getFailedObjectCount());
            } else if (Objects.equals(stats.getMode(), 1)) {
                response.setExecutionBlockedObjectCount(stats.getBlockedObjectCount());
                response.setExecutionFailedObjectCount(stats.getFailedObjectCount());
            }
        }
    }

    private List<InventoryRepairIssueRespVo> issues(InventoryRepairItem row) {
        // 新审计保存完整结构化问题；旧审计只能展示已有原因，不能伪造过去未记录的字段值。
        if (row.getAfterPayload() != null) {
            try {
                JSONObject payload = JSON.parseObject(row.getAfterPayload());
                if (payload != null && payload.get("issues") instanceof JSONArray values && !values.isEmpty()) {
                    return values.toJavaList(InventoryRepairIssueRespVo.class);
                }
            } catch (RuntimeException exception) {
                log.warn("库存补修审计问题解析失败，itemId={}，reason={}", row.getId(), row.getReasonCode(), exception);
            }
        }
        if (row.getStatus() == null || !List.of(3, 4, 6).contains(row.getStatus())) {
            return List.of();
        }
        InventoryRepairIssueRespVo legacy = new InventoryRepairIssueRespVo();
        legacy.setCode(row.getReasonCode() == null || row.getReasonCode().isBlank() ? "REPAIR_UNCLASSIFIED" : row.getReasonCode());
        legacy.setSuggestion(legacySuggestion(legacy.getCode()));
        return List.of(legacy);
    }

    private String legacySuggestion(String code) {
        String next = "请核对原始前后值，补齐唯一来源证据后发起新任务预检。";
        if (code.contains("CAS") || code.contains("CHANGED") || code.contains("PRECHECK")) {
            next = "请先核对并发变化和实际提交结果，再基于当前事实重新预检，不能覆盖旧计划。";
        } else if (code.contains("AMBIGUOUS") || code.contains("CONFLICT") || code.contains("MULTIPLE")) {
            next = "请核对全部候选来源并确认唯一身份，不得任取最小ID或当前余额猜测归属。";
        } else if (code.contains("MISSING") || code.contains("NOT_FOUND")) {
            next = "请补齐缺失的直接来源记录和引用证据，再重新预检，不创建虚构事实。";
        } else if (code.contains("DIMENSION") || code.contains("IDENTITY")) {
            next = "请核对租户、组织、SKU、仓位及系统和外部批次身份，确认一致后重新预检。";
        }
        return "历史审计仅保留该原因码，不能将旧记录视为已重新判定。" + next;
    }

    /**
     * 显式开启后按配置间隔唤醒全部有界槽位，跨实例锁限制全局并发，队列仍以数据库为准。
     */
    @Scheduled(fixedDelayString = "${wms.migration.repair.scheduler.fixed-delay-ms:5000}")
    public void dispatch() {
        if (!schedulerEnabled) {
            return;
        }
        for (int slot = 0; slot < PARALLEL_ORGANIZATIONS; slot++) {
            dispatchSlot(slot);
        }
    }

    private void dispatchSlot(int slot) {
        if (System.nanoTime() < idleUntilNanos.get(slot) || !dispatchingSlots.add(slot)) {
            return;
        }
        submitSlotBatch(slot);
    }

    /**
     * 保留槽位派发标记后排队下一批，不递归执行业务；关闭或拒绝派发时释放标记。
     */
    private void submitSlotBatch(int slot) {
        if (!schedulerEnabled || executor.isShutdown()) {
            dispatchingSlots.remove(slot);
            return;
        }
        try {
            executor.submit(() -> runSlotBatch(slot));
        } catch (RuntimeException exception) {
            dispatchingSlots.remove(slot);
            log.error("库存补修后台派发失败，已落库任务保留排队，slot={}", slot, exception);
        }
    }

    /**
     * 一批结束后通过现有执行器续派，跨批保留去重标记，避免定时唤醒重复占用同一槽位。
     */
    private void runSlotBatch(int slot) {
        boolean continuing = false;
        try {
            continuing = processSlotPage(slot);
        } catch (RuntimeException exception) {
            log.error("库存补修队列处理异常，slot={}", slot, exception);
        } finally {
            // 本批每页的Redis锁均已释放；续派只排队，不持锁、不直接递归处理下一批。
            if (continuing && schedulerEnabled && !Thread.currentThread().isInterrupted()) {
                submitSlotBatch(slot);
            } else {
                dispatchingSlots.remove(slot);
            }
        }
    }

    /**
     * 有任务时连续领取有限页，每页仍重新加锁、读库并独立提交；无进展时交回定时调度。
     *
     * @param slot 全局有界执行槽位
     * @return 本批成功接收过页且仍允许续派
     */
    private boolean processSlotPage(int slot) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        int completed = 0;
        // 同一槽位每批最多四页；预算仅限制下一页领取，不中断正在提交或核对的页。
        for (int page = 0; page < 4 && schedulerEnabled && !Thread.currentThread().isInterrupted()
                && System.nanoTime() < deadline; page++) {
            if (!workOnePage(slot)) {
                idleUntilNanos.set(slot, System.nanoTime() + TimeUnit.SECONDS.toNanos(1));
                return false;
            }
            completed++;
        }
        return completed > 0 && schedulerEnabled && !Thread.currentThread().isInterrupted();
    }

    /**
     * 一次批量刷新本实例执行页的心跳，原阶段与游标条件防止旧心跳触及下一页。
     *
     * <p>心跳一旦中断，执行中的长页会在过期阈值后被标记为待核对并整页回滚，
     * 因此这里必须吞掉异常并告警：让调度器继续下一轮，不能因单次数据库抖动永久停止续期。</p>
     */
    @Scheduled(fixedDelay = 30000)
    public void heartbeat() {
        List<InventoryRepairTask> tasks = new ArrayList<>(activeTasks.values());
        if (tasks.isEmpty()) {
            return;
        }
        try {
            taskMapper.refreshPageHeartbeats(tasks);
        } catch (RuntimeException exception) {
            log.warn("库存补修页心跳续期失败，本实例执行中任务 {} 个，下一轮继续", tasks.size(), exception);
        }
    }

    /**
     * 停机中断本地等待，持久化游标及远程审计用于下次核对。
     */
    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
        // shutdownNow移除的排队批次不会进入finally，停机时统一释放其本地派发标记。
        dispatchingSlots.clear();
    }

    private boolean workOnePage(int slot) {
        String slotLock = WORKER_LOCK + ":slot:" + slot;
        if (!RedissonUtil.tryLock(slotLock, 0, TimeUnit.SECONDS)) {
            return false;
        }
        InventoryRepairTask selected = null;
        try {
            long now = System.nanoTime();
            long previous = staleCheckAtNanos.get();
            if (now >= previous && staleCheckAtNanos.compareAndSet(previous, now + TimeUnit.SECONDS.toNanos(30))) {
                // 本实例正在执行的长页不能被自己标记为过期，否则页提交时状态CAS失败并整页回滚。
                persistService.markStale(activeTasks.keySet());
            }
            // 1. 有界读取候选；待核对仍只查询回执，不能重新执行。
            List<InventoryRepairTask> tasks = taskMapper.selectRunnableTasks(null);
            selected = lockOrganization(tasks);
            if (selected == null) {
                return false;
            }
            // 2. 取得组织锁后重读，禁止使用其他线程提交前的旧游标或旧状态执行。
            List<InventoryRepairTask> current = taskMapper.selectRunnableTasks(selected);
            if (current.isEmpty()) {
                return false;
            }
            InventoryRepairTask task = current.get(0);
            // 保持本地占有对象不变，心跳仅跟随取得组织锁后复读的原页身份。
            BeanUtils.copyProperties(task, selected);
            if (task.getStatus() == 5) {
                recoverOnePage(task, true);
                return false;
            }
            return execute(task);
        } finally {
            if (selected != null) {
                activeTasks.remove(selected.getId(), selected);
                RedissonUtil.unlock(organizationLock(selected));
            }
            RedissonUtil.unlock(slotLock);
        }
    }

    /**
     * 仅在候选集合内竞争组织锁，不在循环中访问数据库；同组织所有任务共用一把锁。
     */
    private InventoryRepairTask lockOrganization(List<InventoryRepairTask> tasks) {
        for (InventoryRepairTask task : tasks) {
            // 本实例仍执行的页不能因Redis锁瞬时失效被另一槽位解释为重启遗留页。
            if (activeTasks.containsKey(task.getId())) {
                continue;
            }
            if (RedissonUtil.tryLock(organizationLock(task), 0, TimeUnit.SECONDS)) {
                if (activeTasks.putIfAbsent(task.getId(), task) == null) {
                    return task;
                }
                RedissonUtil.unlock(organizationLock(task));
            }
        }
        return null;
    }

    private String organizationLock(InventoryRepairTask task) {
        return WORKER_LOCK + ":org:" + task.getTenantId() + ":" + task.getOrgId();
    }

    /**
     * 由管理核对入口持全部调度锁并匹配摘要后，恢复一个原身份的只读拣货预检页。
     *
     * @param management 原子任务ID、原核对摘要及人工恢复原因
     * @return 远程页及本地页审计是否已确认提交，未知结果保持待核对
     */
    boolean resumePrecheckPage(InventoryRepairReconcileReqVo management) {
        // 1. 管理入口已核对完整主子范围；此处再次拒绝非原创建人的执行页、终态页及已变更身份。
        InventoryRepairTask task = taskMapper.selectById(management.getTaskId());
        SimpleUserInfo operator = authorizedUser();
        if (task == null || taskMapper.hasStopRequest(task.getId())
                || !Objects.equals(task.getDeleteFlag(), 0) || !Objects.equals(task.getRepairType(), 3)
                || !Objects.equals(task.getMode(), 0) || !Objects.equals(task.getStatus(), 5)
                || !Objects.equals(task.getCreateBy(), operator.getUserId())
                || !Objects.equals(task.getRequestDigest(), digestService.digest(JSON.parse(task.getScopePayload())))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        InventoryRepairTask attempt = snapshot(task);
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            // 全库根任务已在管理入口认证；远程沿用原子任务固化租户组织，而非操作者当前所在组织。
            SecurityUserInfo context = SecurityUserInfo.build(task.getTenantId(), task.getOrgId(), task.getCreateBy());
            SecurityUtil.setUser(context);
            HuakeSecurityContextHolder.setContext(context);
            InventoryRepairSubmitReqVo scope = JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class);
            InventoryRepairBatchReqDto request = remoteRequest(task, scope);
            // 2. 同一任务、租户组织、原步骤和游标先查回执；确认未提交才重放只读预检。
            BaseResult<InventoryRepairBatchRespDto> queried = queryRemote(request);
            // 查询失败不推定为空回执；仅明确的未完成空页允许在原身份下重放mode=0预检。
            if (queried == null || !queried.isSuccess() || queried.getData() == null || queried.getData().getItems() == null) {
                log.warn("原拣货预检回执查询未确认，保留待核对，taskId={}", task.getId());
                return false;
            }
            InventoryRepairBatchRespDto page = queried.getData();
            if (page.getItems().isEmpty() && Boolean.FALSE.equals(page.getFinished())
                    && Objects.equals(page.getNextCursorId(), task.getCursorId())) {
                log.info("人工恢复原拣货预检页，taskId={}，step={}，cursor={}，operatorId={}，digest={}",
                        task.getId(), request.getStep(), request.getCursorId(), operator.getUserId(), management.getExpectedDigest());
                // 仅原只读预检被证明确未提交后补齐ERP来源，不能把缺证据的请求作为完整预检落审计。
                localRepairService.loadPickingScope(request);
                BaseResult<InventoryRepairBatchRespDto> processed = processRemote(request);
                page = processed != null && processed.isSuccess() ? processed.getData() : null;
            }
            if (page == null || page.getItems() == null || page.getFinished() == null
                    || page.getItems().stream().anyMatch(Objects::isNull)
                    || page.getItems().isEmpty() && !page.getFinished()) {
                return false;
            }
            if (!claimRecovery(task)) {
                return false;
            }
            persistService.acceptResumedPrecheckPage(task, page, scope.getSteps(), management);
            return true;
        } catch (RuntimeException exception) {
            persistService.uncertain(attempt, "REPAIR_RECOVERY_LOCAL_RESULT_UNKNOWN");
            log.warn("人工恢复的原拣货预检页仍待核对，taskId={}", task.getId(), exception);
            return false;
        } finally {
            SecurityUtil.clearUser();
            if (previous != null) {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }

    /**
     * 已持全部槽位锁的停止收尾接管原页，支持重启后遗留status1，不依赖后台markStale。
     *
     * @param task 已授权停止根内审计一致的原在途页
     */
    void drainStoppedPage(InventoryRepairTask task) {
        if (!List.of(1, 5).contains(task.getStatus()) || !taskMapper.hasStopRequest(task.getId())
                || !Objects.equals(task.getRequestDigest(), digestService.digest(JSON.parse(task.getScopePayload())))) {
            return;
        }
        if (task.getStatus() == 1) {
            // ERP执行已经由全部槽位锁隔离；status5仅表示待证明，不能据此判定远程回滚。
            persistService.uncertain(task, "REPAIR_STOP_REQUIRES_RECONCILIATION");
            task = taskMapper.selectById(task.getId());
        }
        if (task == null || task.getStatus() != 5 || localRepairService.isLocal(task.getRepairType())
                && !localRepairService.algorithmPage(task, JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class))
                || Objects.equals(task.getRepairType(), 3) && Objects.equals(task.getMode(), 0)) {
            return;
        }
        recoverOnePage(task, false);
    }

    private void recoverOnePage(InventoryRepairTask task, boolean allowEscalation) {
        InventoryRepairTask attempt = snapshot(task);
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            SecurityUserInfo context = SecurityUserInfo.build(task.getTenantId(), task.getOrgId(), task.getCreateBy());
            SecurityUtil.setUser(context);
            HuakeSecurityContextHolder.setContext(context);
            taskMapper.update(null, new LambdaUpdateWrapper<InventoryRepairTask>()
                    .eq(InventoryRepairTask::getId, task.getId()).eq(InventoryRepairTask::getStatus, 5)
                    .eq(InventoryRepairTask::getTenantId, task.getTenantId()).eq(InventoryRepairTask::getOrgId, task.getOrgId())
                    .set(InventoryRepairTask::getHeartbeatAt, LocalDateTime.now()));
            recoveryPersistService.observe(task, true);
            InventoryRepairSubmitReqVo scope = JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class);
            if (localRepairService.algorithmPage(task, scope)) {
                if (!allowEscalation && !localRepairService.sealStoppedAlgorithmPage(task)) {
                    return;
                }
                if (claimRecovery(task)) {
                    if (allowEscalation) {
                        localRepairService.processPage(task, scope);
                    } else {
                        localRepairService.acceptKnownAlgorithmPage(task, scope);
                    }
                }
                return;
            }
            if (localRepairService.isLocal(task.getRepairType())) {
                // 本地业务、审计和游标同事务。已提交页会推进游标；原页待核对不能重新执行业务。
                // 保留最初异常及原身份，人工核实原事务后再决定后续操作。
                return;
            }
            InventoryRepairBatchReqDto request = remoteRequest(task, scope);
            BaseResult<InventoryRepairBatchRespDto> result = queryRemote(request);
            if (result == null || !result.isSuccess() || result.getData() == null
                    || result.getData().getItems() == null
                    || result.getData().getItems().isEmpty() && !Boolean.TRUE.equals(result.getData().getFinished())) {
                return;
            }
            if (!claimRecovery(task)) {
                return;
            }
            persistService.acceptPage(task, result.getData(), scope.getSteps());
            log.info("库存补修远程结果已核实，taskId={}，cursor={}", task.getId(), task.getCursorId());
        } catch (RuntimeException exception) {
            persistService.uncertain(attempt, "REPAIR_RECOVERY_LOCAL_RESULT_UNKNOWN");
            log.warn("库存补修远程结果仍待核对，taskId={}", task.getId(), exception);
        } finally {
            if (allowEscalation) {
                recoveryService.escalate(attempt);
            }
            SecurityUtil.clearUser();
            if (previous != null) {
                HuakeSecurityContextHolder.setContext(previous);
                SecurityUtil.setUser(previous);
            }
        }
    }

    /**
     * 沿原身份执行并确认一页，仅成功接收后允许连续领取；未知、失败或竞争丢失立即让出。
     *
     * @param task 重新读取的持久化任务身份
     * @return 本页结果是否已确认提交
     */
    private boolean execute(InventoryRepairTask task) {
        long started = System.nanoTime();
        boolean recovering = task.getStatus() == 1;
        boolean dispatchingNewPage = false;
        InventoryRepairTask attempt = snapshot(task);
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        SecurityUserInfo context = SecurityUserInfo.build(task.getTenantId(), task.getOrgId(), task.getCreateBy());
        try {
            SecurityUtil.setUser(context);
            HuakeSecurityContextHolder.setContext(context);
            task.setStatus(1);
            task.setHeartbeatAt(LocalDateTime.now());
            if (task.getStartedAt() == null) {
                task.setStartedAt(LocalDateTime.now());
            }
            if (!claimPage(task, attempt)) {
                return false;
            }
            InventoryRepairSubmitReqVo scope = JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class);
            if (localRepairService.isLocal(task.getRepairType())) {
                if (recovering && !localRepairService.algorithmPage(task, scope)) {
                    // 重启遗留的执行中本地页可能提交结果未知，禁止将恢复领取当作业务重试。
                    persistService.uncertain(attempt, "REPAIR_LOCAL_RESULT_REQUIRES_RECONCILIATION");
                    return false;
                }
                localRepairService.processPage(task, scope);
                log.info("ERP库存补修页已提交，taskId={}，type={}，status={}，cursor={}，elapsedMs={}",
                        task.getId(), task.getRepairType(), task.getStatus(), task.getCursorId(),
                        (System.nanoTime() - started) / 1_000_000);
                return true;
            }
            InventoryRepairBatchReqDto request = remoteRequest(task, scope);
            long sourceStarted = System.nanoTime();
            if (!recovering && !loadRemoteSources(task, request)) {
                return false;
            }
            // 重启遗留的执行中页先查实际回执，不能将未知结果当作未执行。
            dispatchingNewPage = !recovering;
            long remoteStarted = System.nanoTime();
            BaseResult<InventoryRepairBatchRespDto> result = recovering
                    ? queryRemote(request) : processRemote(request);
            long remoteFinished = System.nanoTime();
            dispatchingNewPage = false;
            if (result == null || !result.isSuccess() || result.getData() == null
                    || result.getData().getItems() == null
                    || result.getData().getItems().isEmpty() && !Boolean.TRUE.equals(result.getData().getFinished())) {
                persistService.uncertain(attempt, "REPAIR_REMOTE_RESULT_UNKNOWN");
                return false;
            }
            persistService.acceptPage(task, result.getData(), scope.getSteps());
            // acceptPage 的代理事务已经提交，此处才能打印完成统计。
            log.info("库存补修页已确认，taskId={}，step={}，cursor={}，scanned={}，repaired={}，skipped={}，blocked={}，status={}",
                    task.getId(), request.getStep(), task.getCursorId(), task.getScannedCount(), task.getRepairedCount(),
                    task.getSkippedCount(), task.getBlockedCount(), task.getStatus());
            log.info("库存补修页耗时，taskId={}，step={}，mode={}，fromCursor={}，sourceMs={}，remoteMs={}，acceptMs={}，elapsedMs={}",
                    task.getId(), request.getStep(), task.getMode(), attempt.getCursorId(),
                    (remoteStarted - sourceStarted) / 1_000_000, (remoteFinished - remoteStarted) / 1_000_000,
                    (System.nanoTime() - remoteFinished) / 1_000_000, (System.nanoTime() - started) / 1_000_000);
            return true;
        } catch (RuntimeException exception) {
            if (dispatchingNewPage && exception instanceof EncodeException) {
                // 仅新业务页的请求编码失败能证明未发送；恢复查询失败不能否定此前业务执行。
                persistService.failBeforeDispatch(attempt, "REPAIR_REQUEST_ENCODING_FAILED_BEFORE_DISPATCH");
                log.error("库存补修请求编码失败，业务页未发送，taskId={}，cursor={}",
                        task.getId(), attempt.getCursorId(), exception);
                return false;
            }
            if (exception instanceof DocumentRepairExecutionException local && local.isRolledBack()) {
                String causeCode = local.getCause() instanceof NullPointerException
                        ? "REPAIR_LOCAL_PAGE_NULL_REFERENCE" : safeErrorCode(local.getCause());
                persistService.failRolledBack(attempt, causeCode);
                log.error("库存补修本地页已确认回滚，taskId={}，cursor={}，原错误={}",
                        task.getId(), attempt.getCursorId(), causeCode, local);
                return false;
            }
            persistService.uncertain(attempt, safeErrorCode(exception));
            log.error("库存补修页结果待核对，taskId={}，cursor={}", task.getId(), task.getCursorId(), exception);
            return false;
        } finally {
            SecurityUtil.clearUser();
            if (previous != null) {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }

    /**
     * 停止请求与领取CAS共享短锁，已领取页视为在途；锁外才允许读取来源或调用远程。
     */
    private boolean claimPage(InventoryRepairTask task, InventoryRepairTask original) {
        String lock = HistoricalInventoryRepairReconcileService.ADMISSION_LOCK;
        if (!RedissonUtil.tryLock(lock, 0, TimeUnit.SECONDS)) {
            return false;
        }
        try {
            return !taskMapper.hasStopRequest(task.getId())
                    && taskMapper.update(task, new LambdaUpdateWrapper<InventoryRepairTask>()
                    .eq(InventoryRepairTask::getId, task.getId())
                    .eq(InventoryRepairTask::getTenantId, task.getTenantId()).eq(InventoryRepairTask::getOrgId, task.getOrgId())
                    .eq(InventoryRepairTask::getStatus, original.getStatus())
                    .lt(original.getStatus() == 1, InventoryRepairTask::getHeartbeatAt,
                            LocalDateTime.now().minusMinutes(STALE_HEARTBEAT_MINUTES))
                    .eq(original.getStatus() == 1, InventoryRepairTask::getHeartbeatAt, original.getHeartbeatAt())
                    .eq(InventoryRepairTask::getCurrentStep, task.getCurrentStep())
                    .eq(InventoryRepairTask::getCursorId, task.getCursorId())) == 1;
        } finally {
            RedissonUtil.unlock(lock);
        }
    }

    private boolean loadRemoteSources(InventoryRepairTask task, InventoryRepairBatchReqDto request) {
        try {
            if (task.getRepairType() == 3) {
                localRepairService.loadPickingScope(request);
            } else if (task.getRepairType() == 4) {
                localRepairService.loadOwnershipScope(request);
            } else if (task.getRepairType() == 8 && request.getStep() == 1) {
                localRepairService.loadAllocationScope(request);
            } else if (task.getRepairType() == 5) {
                localRepairService.loadEcommerceScope(request);
            }
            return true;
        } catch (RuntimeException exception) {
            // 此处只读失败，尚未发送业务执行；不能待核对一个根本不存在的远程结果。
            persistService.failBeforeDispatch(task, "REPAIR_SOURCE_READ_FAILED_BEFORE_DISPATCH");
            log.error("库存补修来源读取失败，业务页未发送，taskId={}，type={}，cursor={}",
                    task.getId(), task.getRepairType(), task.getCursorId(), exception);
            return false;
        }
    }

    private String safeErrorCode(Throwable exception) {
        Throwable current = exception;
        for (int depth = 0; current != null && depth < 8; depth++) {
            String code = current.getMessage();
            if (code != null && code.matches("^[A-Z][A-Z0-9_]+$")
                    && (code.startsWith("REPAIR_") || code.startsWith("HISTORICAL_")
                    || code.startsWith("SALE_RETURN_") || code.startsWith("TRANSFER_"))) {
                return code;
            }
            current = current.getCause();
        }
        return "REPAIR_REMOTE_OR_LOCAL_RESULT_UNKNOWN";
    }

    private InventoryRepairBatchReqDto remoteRequest(InventoryRepairTask task, InventoryRepairSubmitReqVo scope) {
        InventoryRepairBatchReqDto request = new InventoryRepairBatchReqDto();
        request.setResponseVersion(2);
        request.setRepairType(task.getRepairType());
        request.setTaskId(task.getId());
        request.setPrecheckTaskId(task.getPrecheckTaskId());
        request.setTenantId(task.getTenantId());
        request.setOrgId(task.getOrgId());
        request.setOperatorId(task.getCreateBy());
        request.setMode(task.getMode());
        request.setStep(scope.getSteps().get(task.getCurrentStep()));
        request.setCursorId(task.getCursorId());
        request.setAllOrg(scope.getAllOrg());
        request.setSkuPdIds(scope.getSkuPdIds());
        request.setBillIds(scope.getBillIds());
        return request;
    }

    private BaseResult<InventoryRepairBatchRespDto> processRemote(InventoryRepairBatchReqDto request) {
        return request.getRepairType() == 8 ? wmsClient.processReceiptBatchRepair(request)
                : wmsClient.processInventoryFactRepair(request);
    }

    private BaseResult<InventoryRepairBatchRespDto> queryRemote(InventoryRepairBatchReqDto request) {
        return request.getRepairType() == 8 ? wmsClient.queryReceiptBatchRepair(request)
                : wmsClient.queryInventoryFactRepair(request);
    }

    private boolean claimRecovery(InventoryRepairTask task) {
        if (taskMapper.update(null, new LambdaUpdateWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getId, task.getId()).eq(InventoryRepairTask::getStatus, 5)
                .eq(InventoryRepairTask::getTenantId, task.getTenantId()).eq(InventoryRepairTask::getOrgId, task.getOrgId())
                .eq(InventoryRepairTask::getCurrentStep, task.getCurrentStep()).eq(InventoryRepairTask::getCursorId, task.getCursorId())
                .set(InventoryRepairTask::getStatus, 1).set(InventoryRepairTask::getFinishedAt, null)) != 1) {
            return false;
        }
        task.setStatus(1);
        task.setFinishedAt(null);
        return true;
    }

    private InventoryRepairTask snapshot(InventoryRepairTask task) {
        InventoryRepairTask copy = new InventoryRepairTask();
        BeanUtils.copyProperties(task, copy);
        return copy;
    }

    private SimpleUserInfo authorizedUser() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || !JHLongUtil.isNotNullOrZero(simpleUser.getUserId())
                || !JHLongUtil.isNotNullOrZero(simpleUser.getTenantId()) || !JHLongUtil.isNotNullOrZero(simpleUser.getOrgId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return simpleUser;
    }

    private void normalize(InventoryRepairSubmitReqVo request, SimpleUserInfo user) {
        if (!Objects.equals(request.getOrgId(), user.getOrgId()) || request.getRepairType() == null
                || request.getRepairType() < 1 || request.getRepairType() > 8
                || request.getMode() == null || request.getMode() < 0 || request.getMode() > 1
                || request.getRequestKey() == null || request.getRequestKey().isBlank() || request.getRequestKey().length() > 100
                || request.getMode() == 1 && !JHLongUtil.isNotNullOrZero(request.getPrecheckTaskId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        List<Long> skus = request.getSkuPdIds() == null ? List.of() : request.getSkuPdIds();
        List<Long> bills = request.getBillIds() == null ? List.of() : request.getBillIds();
        if (skus.size() > 1000 || skus.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id) || id < 0)
                || bills.size() > 1000 || bills.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id) || id < 0)
                || skus.isEmpty() && bills.isEmpty() && !Boolean.TRUE.equals(request.getAllOrg())
                || request.getRepairType() == 8 && !bills.isEmpty()) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        request.setSkuPdIds(skus.stream().distinct().sorted().toList());
        request.setBillIds(bills.stream().distinct().sorted().toList());
        request.setAllOrg(Boolean.TRUE.equals(request.getAllOrg()));
        int lastStep = request.getRepairType() == 8 ? 3 : List.of(1, 6).contains(request.getRepairType()) ? 2 : 1;
        List<Integer> defaults = request.getRepairType() == 6 ? List.of(1)
                : lastStep == 3 ? List.of(1, 2, 3) : lastStep == 2 ? List.of(1, 2) : List.of(1);
        List<Integer> steps = request.getSteps() == null || request.getSteps().isEmpty() ? defaults : request.getSteps();
        if (steps.stream().anyMatch(step -> step == null || step < 1 || step > lastStep)
                || request.getRepairType() == 6 && steps.size() != 1) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        request.setSteps(steps.stream().distinct().sorted().toList());
    }

    private String scopeDigest(InventoryRepairSubmitReqVo request) {
        InventoryRepairSubmitReqVo scope = new InventoryRepairSubmitReqVo();
        scope.setRepairType(request.getRepairType());
        scope.setOrgId(request.getOrgId());
        scope.setSkuPdIds(request.getSkuPdIds());
        scope.setBillIds(request.getBillIds());
        scope.setAllOrg(request.getAllOrg());
        scope.setSteps(request.getSteps());
        return digestService.digest(scope);
    }

    private InventoryRepairTask findRequest(SimpleUserInfo user, String key) {
        return taskMapper.selectOne(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getTenantId, user.getTenantId()).eq(InventoryRepairTask::getOrgId, user.getOrgId())
                .eq(InventoryRepairTask::getRequestKey, key));
    }

    private InventoryRepairTask requireTask(Long id, SimpleUserInfo user) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        InventoryRepairTask task = taskMapper.selectOne(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getId, id).eq(InventoryRepairTask::getTenantId, user.getTenantId())
                .eq(InventoryRepairTask::getOrgId, user.getOrgId()));
        if (task == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        return task;
    }

    private InventoryRepairTaskRespVo reuse(InventoryRepairTask existing, String digest) {
        if (!Objects.equals(existing.getRequestDigest(), digest)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return toResponse(existing);
    }

    private InventoryRepairTask newTask(InventoryRepairSubmitReqVo request, SimpleUserInfo user, String payload, String digest) {
        InventoryRepairTask task = new InventoryRepairTask();
        task.setTenantId(user.getTenantId());
        task.setOrgId(user.getOrgId());
        task.setCreateBy(user.getUserId());
        task.setUpdateBy(user.getUserId());
        task.setCreateTime(LocalDateTime.now());
        task.setUpdateTime(task.getCreateTime());
        task.setDeleteFlag(0);
        task.setRepairType(request.getRepairType());
        task.setMode(request.getMode());
        task.setRequestKey(request.getRequestKey());
        task.setRequestDigest(digest);
        task.setScopePayload(payload);
        task.setPrecheckTaskId(request.getPrecheckTaskId());
        task.setStatus(0);
        task.setCurrentStep(0);
        task.setCursorId(0L);
        task.setScannedCount(0L);
        task.setRepairedCount(0L);
        task.setSkippedCount(0L);
        task.setBlockedCount(0L);
        return task;
    }

    private InventoryRepairTaskRespVo toResponse(InventoryRepairTask task) {
        InventoryRepairTaskRespVo response = new InventoryRepairTaskRespVo();
        BeanUtils.copyProperties(task, response);
        response.setFinished(task.getStatus() >= 2 && task.getStatus() <= 4);
        return response;
    }
}
