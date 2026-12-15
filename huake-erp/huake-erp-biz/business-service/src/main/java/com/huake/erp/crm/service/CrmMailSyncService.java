package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.constants.CrmConstant;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmMailSyncTaskReqVo;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmMailSyncTaskVo;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 客户列表同步邮件任务服务
 *
 * <p>私海/公海客户列表的「同步邮件」按钮按当前列表查询条件（全部）或已勾选客户提交任务，
 * 任务异步执行，复用实时归档链路 {@code processCustomerMailBinding -> processEmailBinding -> buildAndSaveCrmMailRelation}
 * 把客户联系人邮箱与历史邮件重新对齐写入 {@code crm_mail_relation}。</p>
 *
 * <p>幂等：表结构上依赖 {@code uk_customer_mail(customer_id, mail_id, mail)} 唯一索引，
 * 应用层按客户已存在的「邮件id|收件邮箱」组合做差集，已有关系不更新、不重复插入。
 * 同一封邮件发给同一客户的多个联系邮箱会生成多条 mailId 相同、mail 不同的记录，属于正常业务数据。</p>
 *
 * @author mcf
 * @date 2026/12/04
 */
@Slf4j
@Service
public class CrmMailSyncService {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private CrmMailRelationService crmMailRelationService;
    @Resource
    private SysContactService sysContactService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 提交同步邮件任务
     *
     * @param reqVo 提交参数：列表场景、同步范围、已选客户或列表查询条件
     * @return 已提交的任务信息（含预估完成时长）
     */
    public BaseResult<CrmMailSyncTaskVo> submitSyncTask(CrmMailSyncTaskReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_SCOPE_INVALID);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        String scene = StrUtil.trim(reqVo.getScene());
        String scope = StrUtil.trim(reqVo.getScope());

        String permission = getScenePermission(scene);
        if (Objects.isNull(permission)) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_SCENE_INVALID);
        }
        if (!hasPermission(user, permission)) {
            throw new ServiceException(CustomerErrorCode.MAIL_SYNC_NO_PERMISSION);
        }
        if (!CrmConstant.MAIL_SYNC_SCOPE_ALL.equals(scope) && !CrmConstant.MAIL_SYNC_SCOPE_SELECTED.equals(scope)) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_SCOPE_INVALID);
        }

        List<Long> customerIds = resolveCustomerIds(reqVo, scene, scope);
        if (CrmConstant.MAIL_SYNC_SCOPE_SELECTED.equals(scope) && CollUtil.isEmpty(customerIds)) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_PLEASE_SELECT_CUSTOMER);
        }
        // 筛选条件下没有客户不报错：照常建任务，任务结束反馈「新增 0 条」，与列表页无数据场景一致

        // 组织维度互斥：已有未执行完成的任务时不再创建新任务
        String lockKey = buildLockKey(user.getTenantId(), user.getOrgId());
        if (Boolean.TRUE.equals(RedisUtil.hasKey(lockKey))) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_TASK_IS_RUNNING);
        }
        String taskId = String.valueOf(IdWorker.getId());
        Boolean locked = RedisUtil.tryLock(lockKey, taskId, CrmConstant.MAIL_SYNC_TASK_EXPIRE_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_TASK_IS_RUNNING);
        }

        CrmMailSyncTaskVo task = new CrmMailSyncTaskVo();
        task.setTaskId(taskId);
        task.setScene(scene);
        task.setScope(scope);
        task.setStatus(CrmConstant.MAIL_SYNC_STATUS_RUNNING);
        task.setTotalCustomers(customerIds.size());
        task.setProcessedCustomers(0);
        task.setInserted(0);
        task.setSkipped(0);
        task.setFailed(0);
        task.setEstimatedMinutes(estimateMinutes(customerIds.size()));
        task.setStartTime(new Date());
        task.setMessage("任务已提交，正在后台执行");

        try {
            saveTask(user, task);
            List<Long> syncCustomerIds = new ArrayList<>(customerIds);
            threadPoolTaskExecutor.execute(() -> runSyncTask(user, task, syncCustomerIds));
        } catch (Exception e) {
            log.error("提交同步邮件任务失败，orgId={}", user.getOrgId(), e);
            task.setStatus(CrmConstant.MAIL_SYNC_STATUS_FAILED);
            task.setEndTime(new Date());
            task.setMessage("任务提交失败，请稍后重试");
            try {
                saveTask(user, task);
            } catch (Exception ex) {
                log.error("保存同步邮件任务失败状态异常，taskId={}", taskId, ex);
            }
            RedisUtil.unlock(lockKey, taskId);
            return BaseResult.ofFail("任务提交失败，请稍后重试");
        }
        return BaseResult.ofSuccess(task);
    }

    /**
     * 查询当前组织最近一次同步邮件任务
     *
     * @param scene 列表场景：private 私海，open 公海
     * @return 任务信息
     */
    public BaseResult<CrmMailSyncTaskVo> getSyncTask(String scene) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String normalizeScene = StrUtil.trim(scene);
        String permission = getScenePermission(normalizeScene);
        if (Objects.isNull(permission)) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_SCENE_INVALID);
        }
        if (!hasPermission(user, permission)) {
            throw new ServiceException(CustomerErrorCode.MAIL_SYNC_NO_PERMISSION);
        }
        CrmMailSyncTaskVo task = getTask(user);
        if (Objects.isNull(task)) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_NO_TASK);
        }
        // 组织级只缓存最近一次任务，场景不一致时视为该场景暂无任务，避免跨页展示错乱
        if (!StrUtil.equals(normalizeScene, task.getScene())) {
            return BaseResult.ofFail(CustomerErrorCode.MAIL_SYNC_NO_TASK);
        }
        return BaseResult.ofSuccess(task);
    }

    /**
     * 异步执行同步任务
     */
    private void runSyncTask(SecurityUserInfo user, CrmMailSyncTaskVo task, List<Long> customerIds) {
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        String lockKey = buildLockKey(tenantId, orgId);
        try {
            SecurityUtil.setUser(user);
            Date endTime = new Date();
            List<List<Long>> customerBatches = ListUtil.partition(customerIds, CrmConstant.MAIL_SYNC_BATCH_SIZE);
            for (List<Long> customerBatch : customerBatches) {
                syncCustomerBatch(customerBatch, orgId, tenantId, endTime, task);
                task.setProcessedCustomers(task.getProcessedCustomers() + customerBatch.size());
                // 每批刷新一次进度，前端可按需查询
                saveTask(user, task);
            }
            task.setStatus(CrmConstant.MAIL_SYNC_STATUS_SUCCESS);
            task.setEndTime(new Date());
            task.setMessage(buildFinishMessage(task));
            log.info("同步邮件任务执行完成，taskId={}，客户总数={}，新增={}，跳过={}，失败={}",
                    task.getTaskId(), task.getTotalCustomers(), task.getInserted(), task.getSkipped(), task.getFailed());
        } catch (Exception e) {
            log.error("同步邮件任务执行失败，taskId={}", task.getTaskId(), e);
            task.setStatus(CrmConstant.MAIL_SYNC_STATUS_FAILED);
            task.setEndTime(new Date());
            // 不把底层异常信息透给前端，详情看服务端日志
            task.setMessage("同步任务执行失败，请稍后重试或联系管理员");
        } finally {
            // 进度保存失败不能影响锁释放和认证上下文清理，否则组织级任务会被长期卡死
            try {
                saveTask(user, task);
            } catch (Exception e) {
                log.error("同步邮件任务保存进度失败，taskId={}", task.getTaskId(), e);
            }
            RedisUtil.unlock(lockKey, task.getTaskId());
            // 线程池复用，任务结束必须清理认证上下文，避免影响后续任务
            SecurityUtil.clearUser();
        }
    }

    /**
     * 按批同步客户
     */
    private void syncCustomerBatch(List<Long> customerBatch, Long orgId, Long tenantId, Date endTime, CrmMailSyncTaskVo task) {
        List<SysContact> sysContacts = sysContactService.getExistMailContactByModuleIds(customerBatch, orgId, tenantId);
        if (CollUtil.isEmpty(sysContacts)) {
            log.info("同步邮件：本批{}个客户均无有邮箱的联系人", customerBatch.size());
            return;
        }
        Map<Long, List<SysContact>> contactsMap = sysContacts.stream()
                .filter(contact -> Objects.nonNull(contact.getModuleId()))
                .collect(Collectors.groupingBy(SysContact::getModuleId));
        for (Long customerId : customerBatch) {
            try {
                syncSingleCustomer(customerId, contactsMap.get(customerId), orgId, tenantId, endTime, task);
            } catch (Exception e) {
                log.error("同步邮件：客户[{}]处理失败", customerId, e);
                task.setFailed(task.getFailed() + 1);
            }
        }
    }

    /**
     * 同步单个客户的邮件关联
     */
    private void syncSingleCustomer(Long customerId, List<SysContact> contacts, Long orgId, Long tenantId,
                                    Date endTime, CrmMailSyncTaskVo task) {
        if (CollUtil.isEmpty(contacts)) {
            return;
        }
        // 客户已存在的「邮件id|收件邮箱」组合，作为应用层差集，保证已有关系不重复插入；
        // 同一封邮件发给多个联系邮箱时 mailId 相同而 mail 不同，属于必须保留的正常数据
        List<String> existMailKeys = crmMailRelationService.getExistMailKeys(customerId, orgId, tenantId);
        MailSyncStat stat = new MailSyncStat(Objects.isNull(existMailKeys) ? new HashSet<>() : new HashSet<>(existMailKeys));
        crmCustomerBaseTwoService.processCustomerMailBinding(customerId, contacts, orgId, tenantId, null, endTime,
                CrmConstant.DEFAULT_CRM_MAIL_TABLE_NAME, stat);
        task.setInserted(task.getInserted() + stat.getInserted());
        task.setSkipped(task.getSkipped() + stat.getSkipped());
        task.setFailed(task.getFailed() + stat.getFailed());
    }

    /**
     * 解析任务命中的客户id
     */
    private List<Long> resolveCustomerIds(CrmMailSyncTaskReqVo reqVo, String scene, String scope) {
        if (CrmConstant.MAIL_SYNC_SCOPE_SELECTED.equals(scope)) {
            return Optional.ofNullable(reqVo.getCustomerIds()).orElse(new ArrayList<>())
                    .stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        }
        if (CrmConstant.MAIL_SYNC_SCENE_PRIVATE.equals(scene)) {
            CrmCustomerBaseDynamicDataPageSelVo query = new CrmCustomerBaseDynamicDataPageSelVo();
            if (CollUtil.isNotEmpty(reqVo.getPrivateQuery())) {
                query = JSON.parseObject(JSON.toJSONString(reqVo.getPrivateQuery()), CrmCustomerBaseDynamicDataPageSelVo.class);
            }
            return crmCustomerBaseService.resolveCustomerIdsByCondition(query);
        }
        CrmOpenPoolQueryReqVo query = new CrmOpenPoolQueryReqVo();
        if (CollUtil.isNotEmpty(reqVo.getOpenQuery())) {
            query = JSON.parseObject(JSON.toJSONString(reqVo.getOpenQuery()), CrmOpenPoolQueryReqVo.class);
        }
        return crmOpenPoolService.resolveCustomerIdsByCondition(query);
    }

    private String getScenePermission(String scene) {
        if (CrmConstant.MAIL_SYNC_SCENE_PRIVATE.equals(scene)) {
            return CrmConstant.MAIL_SYNC_PERMISSION_PRIVATE;
        }
        if (CrmConstant.MAIL_SYNC_SCENE_OPEN.equals(scene)) {
            return CrmConstant.MAIL_SYNC_PERMISSION_OPEN;
        }
        return null;
    }

    private boolean hasPermission(SecurityUserInfo user, String permission) {
        if (Objects.isNull(user) || CollUtil.isEmpty(user.getAuthorities())) {
            return false;
        }
        return user.getAuthorities().stream()
                .filter(Objects::nonNull)
                .anyMatch(authority -> permission.equals(authority.getAuthority()));
    }

    /**
     * 按客户数预估任务完成时长（分钟），最小 1 分钟
     */
    private int estimateMinutes(int customerCount) {
        int minutes = (int) Math.ceil((double) customerCount / CrmConstant.MAIL_SYNC_CUSTOMERS_PER_MINUTE);
        return Math.max(minutes, 1);
    }

    private String buildFinishMessage(CrmMailSyncTaskVo task) {
        if (task.getInserted() == 0 && task.getSkipped() == 0 && task.getFailed() == 0) {
            return CrmConstant.MAIL_SYNC_NO_MATCH_MESSAGE;
        }
        StringBuilder message = new StringBuilder(String.format("%s，新增 %d 条，跳过 %d 条",
                CrmConstant.MAIL_SYNC_FINISH_MESSAGE, task.getInserted(), task.getSkipped()));
        if (task.getFailed() > 0) {
            message.append("，失败 ").append(task.getFailed()).append(" 条");
        }
        return message.toString();
    }

    private String buildLockKey(Long tenantId, Long orgId) {
        return CrmConstant.MAIL_SYNC_TASK_LOCK_KEY_PREFIX + tenantId + ":" + orgId;
    }

    private String buildTaskKey(Long tenantId, Long orgId) {
        return CrmConstant.MAIL_SYNC_TASK_KEY_PREFIX + tenantId + ":" + orgId;
    }

    private void saveTask(SecurityUserInfo user, CrmMailSyncTaskVo task) {
        try {
            RedisUtil.strSet(buildTaskKey(user.getTenantId(), user.getOrgId()), JSON.toJSONString(task),
                    CrmConstant.MAIL_SYNC_TASK_EXPIRE_SECONDS);
        } catch (Exception e) {
            log.warn("同步邮件任务状态写入失败，taskId={}", task.getTaskId(), e);
        }
    }

    private CrmMailSyncTaskVo getTask(SecurityUserInfo user) {
        Object cache = RedisUtil.strGet(buildTaskKey(user.getTenantId(), user.getOrgId()));
        if (Objects.isNull(cache)) {
            return null;
        }
        try {
            return JSON.parseObject(String.valueOf(cache), CrmMailSyncTaskVo.class);
        } catch (Exception e) {
            log.warn("同步邮件任务状态解析失败", e);
            return null;
        }
    }
}
