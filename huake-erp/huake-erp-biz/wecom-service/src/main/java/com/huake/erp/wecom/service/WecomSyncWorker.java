package com.huake.erp.wecom.service;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.wecom.client.WecomApiClient;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomCorpAppMapper;
import com.huake.erp.wecom.dao.WecomDeptMapper;
import com.huake.erp.wecom.dao.WecomExternalCustomerFollowMapper;
import com.huake.erp.wecom.dao.WecomExternalCustomerMapper;
import com.huake.erp.wecom.dao.WecomInternalUserMapper;
import com.huake.erp.wecom.dao.WecomOrgBindMapper;
import com.huake.erp.wecom.dao.WecomSyncTaskMapper;
import com.huake.erp.wecom.dto.WecomSyncExecutionResult;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomOrgBind;
import com.huake.erp.wecom.entity.WecomSyncTask;
import com.huake.erp.wecom.security.WecomSecretCipher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 企微通讯录、外部联系人异步同步执行器。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomSyncWorker {

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor executor;
    @Resource
    private WecomApiClient wecomApiClient;
    @Resource
    private WecomSecretCipher secretCipher;
    @Resource
    private WecomCorpAppMapper corpAppMapper;
    @Resource
    private WecomOrgBindMapper orgBindMapper;
    @Resource
    private WecomDeptMapper deptMapper;
    @Resource
    private WecomInternalUserMapper internalUserMapper;
    @Resource
    private WecomExternalCustomerMapper externalCustomerMapper;
    @Resource
    private WecomExternalCustomerFollowMapper externalCustomerFollowMapper;
    @Resource
    private WecomSyncTaskMapper syncTaskMapper;
    @Resource
    private WecomDepartmentSyncExecutor departmentSyncExecutor;
    @Resource
    private WecomInternalUserSyncExecutor internalUserSyncExecutor;
    @Resource
    private WecomExternalCustomerSyncExecutor externalCustomerSyncExecutor;
    @Resource
    private WecomSyncReconcileExecutor syncReconcileExecutor;

    /**
     * 将同步任务投递到共享线程池，避免阻塞管理端HTTP请求。
     */
    public void submit(Long syncTaskId, Long tenantId) {
        submit(syncTaskId, tenantId, null, null);
    }

    /**
     * 将持有中的组织同步锁交由Worker，在任务所有结束路径上统一释放。
     */
    public void submit(Long syncTaskId, Long tenantId, String lockKey, String lockValue) {
        log.info("提交企微同步任务到线程池，syncTaskId = {}, tenantId = {}", syncTaskId, tenantId);
        try {
            executor.execute(() -> execute(syncTaskId, tenantId, lockKey, lockValue));
        } catch (RuntimeException e) {
            log.error("企微同步任务投递线程池失败，syncTaskId = {}, tenantId = {}",
                    syncTaskId, tenantId, e);
            markSubmitFailed(syncTaskId, tenantId);
            releaseLock(lockKey, lockValue);
        }
    }

    /**
     * 执行单个同步任务。
     * 企微部门、内部员工和外部联系人仅镜像至wecom_*表，不写入ERP系统组织与员工主数据。
     */
    public void execute(Long syncTaskId, Long tenantId) {
        execute(syncTaskId, tenantId, null, null);
    }

    /**
     * 执行单个同步任务，并在所有完成路径释放创建任务时传入的分布式锁。
     */
    public void execute(Long syncTaskId, Long tenantId, String lockKey, String lockValue) {
        try {
            log.info("开始执行企微同步任务，syncTaskId = {}, tenantId = {}", syncTaskId, tenantId);
            WecomSyncTask task = syncTaskMapper.selectByIdForWorker(syncTaskId, tenantId);
            if (task == null || !WecomConstants.SyncTaskStatus.PENDING.getValue().equals(task.getTaskStatus())) {
                log.warn("企微同步任务不存在或状态不可执行，syncTaskId = {}, tenantId = {}", syncTaskId, tenantId);
                return;
            }
            WecomOrgBind orgBind = orgBindMapper.selectByIdAndTenant(task.getOrgBindId(), task.getTenantId());
            if (orgBind == null || !WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(orgBind.getBindStatus())) {
                fail(task, "WECOM_ORG_BIND_NOT_ACTIVE", "企微组织绑定未激活", false);
                return;
            }

            Date startTime = new Date();
            int started = syncTaskMapper.markRunning(
                    task.getSyncTaskId(), task.getTenantId(),
                    WecomConstants.SyncTaskStatus.PENDING.getValue(),
                    WecomConstants.SyncTaskStatus.RUNNING.getValue(),
                    startTime, CommonConstants.SYSTEM_BY);
            if (started == 0) {
                log.info("企微同步任务已被其他线程处理，跳过执行：syncTaskId = {}, tenantId = {}",
                        task.getSyncTaskId(), task.getTenantId());
                return;
            }
            task.setTaskStatus(WecomConstants.SyncTaskStatus.RUNNING.getValue());
            task.setStartTime(startTime);
            WecomConstants.SyncTaskType taskType;
            try {
                taskType = WecomConstants.SyncTaskType.fromValue(task.getTaskType());
            } catch (RuntimeException invalidTaskType) {
                fail(task, "WECOM_SYNC_TASK_TYPE_INVALID", truncate(invalidTaskType.getMessage(), 1000), false);
                return;
            }
            boolean directoryTask = isDirectoryTask(taskType);
            if (directoryTask) {
                orgBindMapper.updateSyncStatus(
                        orgBind.getOrgBindId(), orgBind.getTenantId(),
                        WecomConstants.SyncStatus.RUNNING.getValue(), null,
                        CommonConstants.SYSTEM_BY, startTime);
            }

            try {
                WecomSyncExecutionResult result = executeByType(taskType, orgBind, task.getSyncTaskId());
                Date finishTime = new Date();
                Integer completedStatus = result.getFailCount() == 0
                        ? WecomConstants.SyncTaskStatus.SUCCESS.getValue()
                        : result.getSuccessCount() > 0
                        ? WecomConstants.SyncTaskStatus.PARTIAL.getValue()
                        : WecomConstants.SyncTaskStatus.FAILED.getValue();
                task.setTaskStatus(completedStatus);
                task.setTotalCount(result.getTotalCount());
                task.setSuccessCount(result.getSuccessCount());
                task.setFailCount(result.getFailCount());
                task.setErrorCode(result.getErrorCode());
                task.setErrorMessage(result.getErrorMessage());
                task.setFinishTime(finishTime);
                task.setUpdateBy(CommonConstants.SYSTEM_BY);
                syncTaskMapper.markCompleted(task);
                if (directoryTask) {
                    Integer syncStatus = result.getFailCount() == 0
                            ? WecomConstants.SyncStatus.SUCCESS.getValue()
                            : result.getSuccessCount() > 0
                            ? WecomConstants.SyncStatus.PARTIAL.getValue()
                            : WecomConstants.SyncStatus.FAILED.getValue();
                    Date lastFullSyncTime = isFullDirectoryTask(taskType)
                            && result.getFailCount() == 0 ? finishTime : null;
                    orgBindMapper.updateSyncStatus(
                            orgBind.getOrgBindId(), orgBind.getTenantId(), syncStatus,
                            lastFullSyncTime, CommonConstants.SYSTEM_BY, finishTime);
                }
                log.info("企微同步任务执行完成，syncTaskId = {}, tenantId = {}, taskType = {}, totalCount = {}, successCount = {}, failCount = {}",
                        syncTaskId, tenantId, taskType, result.getTotalCount(),
                        result.getSuccessCount(), result.getFailCount());
            } catch (Exception e) {
                log.error("企微同步任务失败，syncTaskId = {}, orgBindId = {}, tenantId = {}",
                        syncTaskId, task.getOrgBindId(), task.getTenantId(), e);
                fail(task, "WECOM_SYNC_FAILED", truncate(e.getMessage(), 1000),
                        directoryTask);
            }
        } finally {
            releaseLock(lockKey, lockValue);
        }
    }

    /**
     * 执行器拒绝任务时将任务置为终态，避免前端长期轮询待执行状态。
     */
    private void markSubmitFailed(Long syncTaskId, Long tenantId) {
        syncTaskMapper.markFailed(
                syncTaskId, tenantId, WecomConstants.SyncTaskStatus.FAILED.getValue(),
                "WECOM_SYNC_TASK_SUBMIT_FAILED", "同步任务提交线程池失败",
                new Date(), CommonConstants.SYSTEM_BY);
    }

    /**
     * 仅释放当前任务持有的锁值，避免超时后误删后续任务的新锁。
     */
    private void releaseLock(String lockKey, String lockValue) {
        if (lockKey == null || lockValue == null) {
            return;
        }
        RedisUtil.unlock(lockKey, lockValue);
        log.debug("企微同步任务锁已释放，lockKey = {}", lockKey);
    }

    /**
     * 按任务类型分发，避免配置对账任务误执行全量通讯录同步。
     */
    private WecomSyncExecutionResult executeByType(WecomConstants.SyncTaskType taskType,
                                                   WecomOrgBind orgBind,
                                                   Long syncTaskId) {
        return switch (taskType) {
            case INITIAL_FULL -> executeDirectorySync(orgBind, syncTaskId, isFullDirectoryTask(taskType));
            case MANUAL_FULL, SCHEDULE_INCREMENTAL, CALLBACK_INCREMENTAL -> {
                executeDirectorySync(orgBind, syncTaskId, isFullDirectoryTask(taskType));
                yield syncReconcileExecutor.reconcileCustomerOwners(orgBind);
            }
            case CUSTOMER_OWNER_RECONCILIATION -> syncReconcileExecutor.reconcileCustomerOwners(orgBind);
            case DEPARTED_USER_DISABLE_RECONCILIATION -> syncReconcileExecutor.reconcileDepartedUsers(orgBind);
            case LEAVE_ASSET_SYNC -> {
                log.info("同步任务类型5仅保留兼容，离职客户继承使用独立任务表，orgBindId = {}", orgBind.getOrgBindId());
                yield WecomSyncExecutionResult.success(0);
            }
        };
    }

    private WecomSyncExecutionResult executeDirectorySync(WecomOrgBind orgBind, Long syncTaskId, boolean fullSync) {
        WecomCorpApp app = corpAppMapper.selectByIdAndTenant(orgBind.getCorpAppId(), orgBind.getTenantId());
        if (app == null) {
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }
        String accessToken = wecomApiClient.getAccessToken(app.getCorpId(),
                secretCipher.decrypt(app.getSecretCiphertext()));
        Long lastSeenTaskId = fullSync ? syncTaskId : null;
        int departmentCount = departmentSyncExecutor.execute(app, accessToken, lastSeenTaskId);
        if (fullSync) {
            deptMapper.markMissingInactive(app.getCorpAppId(), app.getTenantId(), syncTaskId, CommonConstants.SYSTEM_BY, new Date());
        }
        int internalUserCount = internalUserSyncExecutor.execute(orgBind, app, accessToken, lastSeenTaskId);
        if (fullSync) {
            internalUserMapper.markMissingDeparted(
                    app.getCorpAppId(), app.getTenantId(), syncTaskId,
                    new Date(), CommonConstants.SYSTEM_BY);
        }
        // 增量同步可直接把成员更新为离职，全量同步还会把本次缺失成员标记为离职。
        // 两种路径都需要执行离职用户禁用对账；执行器会根据组织开关决定是否处理。
        syncReconcileExecutor.reconcileDepartedUsers(orgBind);
        int externalCustomerCount = externalCustomerSyncExecutor.execute(orgBind, app, accessToken, lastSeenTaskId);
        if (fullSync) {
            Date invalidTime = new Date();
            externalCustomerMapper.markMissingInactive(
                    app.getCorpAppId(), app.getTenantId(), syncTaskId,
                    CommonConstants.SYSTEM_BY, invalidTime);
            externalCustomerFollowMapper.markMissingInactive(
                    app.getCorpAppId(), app.getTenantId(), syncTaskId,
                    CommonConstants.SYSTEM_BY, invalidTime);
        }
        int successCount = departmentCount + internalUserCount + externalCustomerCount;
        log.info("企微通讯录和客户同步完成，orgBindId = {}, corpAppId = {}, departmentCount = {}, internalUserCount = {}, externalCustomerCount = {}",
                orgBind.getOrgBindId(), app.getCorpAppId(), departmentCount,
                internalUserCount, externalCustomerCount);
        return WecomSyncExecutionResult.success(successCount);
    }

    private boolean isDirectoryTask(WecomConstants.SyncTaskType taskType) {
        return taskType == WecomConstants.SyncTaskType.INITIAL_FULL
                || taskType == WecomConstants.SyncTaskType.MANUAL_FULL
                || taskType == WecomConstants.SyncTaskType.SCHEDULE_INCREMENTAL
                || taskType == WecomConstants.SyncTaskType.CALLBACK_INCREMENTAL;
    }

    private boolean isFullDirectoryTask(WecomConstants.SyncTaskType taskType) {
        return taskType == WecomConstants.SyncTaskType.INITIAL_FULL
                || taskType == WecomConstants.SyncTaskType.MANUAL_FULL;
    }

    private void fail(WecomSyncTask task, String errorCode, String errorMessage, boolean updateOrgSyncStatus) {
        Date finishTime = new Date();
        syncTaskMapper.markFailed(
                task.getSyncTaskId(), task.getTenantId(),
                WecomConstants.SyncTaskStatus.FAILED.getValue(),
                errorCode, errorMessage, finishTime, CommonConstants.SYSTEM_BY);
        if (updateOrgSyncStatus) {
            orgBindMapper.updateSyncStatus(
                    task.getOrgBindId(), task.getTenantId(),
                    WecomConstants.SyncStatus.FAILED.getValue(), null,
                    CommonConstants.SYSTEM_BY, finishTime);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "未知错误";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

}
