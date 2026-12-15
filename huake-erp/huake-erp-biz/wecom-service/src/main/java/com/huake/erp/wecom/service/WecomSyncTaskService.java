package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomOrgBindMapper;
import com.huake.erp.wecom.dao.WecomSyncTaskMapper;
import com.huake.erp.wecom.entity.WecomOrgBind;
import com.huake.erp.wecom.entity.WecomSyncTask;
import com.huake.erp.wecom.vo.resp.SyncTaskRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * 企业微信同步任务服务。
 *
 * @author sunxk
 * @since 2026-08-05
 */
@Slf4j
@Service
public class WecomSyncTaskService extends ServiceImpl<WecomSyncTaskMapper, WecomSyncTask> {

    /**
     * 单个组织同一同步并发组的分布式锁前缀。
     */
    private static final String SYNC_TASK_LOCK_PREFIX = "wecom:sync-task:lock:";
    /**
     * 同步线程异常中断时的兜底过期时间。正常情况下由Worker任务结束时主动释放。
     */
    private static final long SYNC_TASK_LOCK_TIMEOUT_HOURS = 6L;

    @Resource
    private WecomOrgBindMapper orgBindMapper;
    @Resource
    private WecomSyncWorker syncWorker;
    @Resource
    private WecomResponseAssembler responseAssembler;

    /**
     * 由管理端发起同步。任务入队后立即返回，调用方通过最近任务接口轮询状态。
     */
    @Transactional(rollbackFor = Exception.class)
    public SyncTaskRespVo startSyncTask(Long orgBindId, Integer requestedTaskType) {
        Long tenantId = requireTenantId();
        WecomOrgBind bind = requireOrgBind(orgBindId, tenantId);
        WecomConstants.SyncTaskType taskType;
        try {
            taskType = requestedTaskType == null
                    ? WecomConstants.SyncTaskType.MANUAL_FULL
                    : WecomConstants.SyncTaskType.fromValue(requestedTaskType);
        } catch (RuntimeException e) {
            throw new ServiceException(WecomErrorCode.SYNC_TASK_TYPE_INVALID);
        }
        return createTask(bind, taskType);
    }

    /**
     * 分页查询当前租户、指定组织的同步任务。
     */
    public Page<SyncTaskRespVo> pageSyncTasks(Long orgBindId, long pageNo, long pageSize) {
        Long tenantId = requireTenantId();
        requireOrgBind(orgBindId, tenantId);
        Page<WecomSyncTask> page = page(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<WecomSyncTask>()
                        .eq(WecomSyncTask::getOrgBindId, orgBindId)
                        .eq(WecomSyncTask::getTenantId, tenantId)
                        .orderByDesc(WecomSyncTask::getCreateTime)
                        .orderByDesc(WecomSyncTask::getSyncTaskId));
        return responseAssembler.copyPage(
                page, page.getRecords().stream().map(responseAssembler::toSyncTaskVo).toList());
    }

    /**
     * 查询当前租户可访问的同步任务详情。
     */
    public SyncTaskRespVo getSyncTask(Long syncTaskId) {
        Long tenantId = requireTenantId();
        WecomSyncTask task = baseMapper.selectByIdForWorker(syncTaskId, tenantId);
        if (task == null) {
            throw new ServiceException(WecomErrorCode.SYNC_TASK_NOT_FOUND);
        }
        requireOrgBind(task.getOrgBindId(), tenantId);
        return responseAssembler.toSyncTaskVo(task);
    }

    /**
     * 查询组织最近一次同步任务。没有任务记录时返回{@code null}。
     *
     * <p>前端仅在状态为0待执行或1执行中时继续轮询；2成功、3部分成功、4失败和5取消
     * 均为终态，应停止轮询。</p>
     */
    public SyncTaskRespVo getLatestSyncTask(Long orgBindId) {
        Long tenantId = requireTenantId();
        requireOrgBind(orgBindId, tenantId);
        WecomSyncTask task = baseMapper.selectLatestByOrgBind(orgBindId, tenantId);
        return task == null ? null : responseAssembler.toSyncTaskVo(task);
    }

    /**
     * 创建并异步提交任务。回调、首次激活和组织配置变更等非HTTP入口同样通过此方法，
     * 保证所有同步任务使用一致的并发控制。
     */
    @Transactional(rollbackFor = Exception.class)
    public SyncTaskRespVo createTask(WecomOrgBind bind, WecomConstants.SyncTaskType taskType) {
        if (!WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(bind.getBindStatus())) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_ACTIVE);
        }

        Integer concurrentTaskType = isDirectoryTask(taskType) ? null : taskType.getValue();
        WecomSyncTask currentTask = findPendingOrRunning(bind, concurrentTaskType);
        if (currentTask != null) {
            return responseAssembler.toSyncTaskVo(currentTask);
        }

        Long syncTaskId = IdWorker.getId();
        String lockKey = buildLockKey(bind, taskType);
        String lockValue = String.valueOf(syncTaskId);
        if (!Boolean.TRUE.equals(RedisUtil.tryLock(
                lockKey, lockValue, SYNC_TASK_LOCK_TIMEOUT_HOURS, TimeUnit.HOURS))) {
            currentTask = findPendingOrRunning(bind, concurrentTaskType);
            if (currentTask != null) {
                return responseAssembler.toSyncTaskVo(currentTask);
            }
            throw new ServiceException(WecomErrorCode.SYNC_TASK_PROCESSING);
        }

        boolean lockTransferred = false;
        try {
            currentTask = findPendingOrRunning(bind, concurrentTaskType);
            if (currentTask != null) {
                return responseAssembler.toSyncTaskVo(currentTask);
            }

            WecomSyncTask task = new WecomSyncTask();
            task.setSyncTaskId(syncTaskId);
            task.setOrgBindId(bind.getOrgBindId());
            task.setTaskType(taskType.getValue());
            task.setTaskStatus(WecomConstants.SyncTaskStatus.PENDING.getValue());
            task.setTotalCount(0);
            task.setSuccessCount(0);
            task.setFailCount(0);
            task.setRetryCount(0);
            task.setTenantId(bind.getTenantId());
            prepareSystemInsert(task);
            baseMapper.insertSyncTask(task);
            submitAfterCommit(syncTaskId, bind.getTenantId(), lockKey, lockValue);
            lockTransferred = true;
            log.info("企微同步任务创建完成，syncTaskId = {}, orgBindId = {}, taskType = {}", syncTaskId, bind.getOrgBindId(), taskType);
            return responseAssembler.toSyncTaskVo(task);
        } finally {
            if (!lockTransferred) {
                RedisUtil.unlock(lockKey, lockValue);
            }
        }
    }

    /**
     * 企微目录同步任务需要互斥；两个独立对账任务只阻止同类型重复提交。
     */
    private String buildLockKey(WecomOrgBind bind, WecomConstants.SyncTaskType taskType) {
        String concurrencyGroup = isDirectoryTask(taskType)
                ? "directory" : String.valueOf(taskType.getValue());
        return SYNC_TASK_LOCK_PREFIX + bind.getTenantId() + ":" + bind.getOrgBindId()
                + ":" + concurrencyGroup;
    }

    private WecomSyncTask findPendingOrRunning(WecomOrgBind bind, Integer concurrentTaskType) {
        return baseMapper.selectPendingOrRunning(
                bind.getOrgBindId(), bind.getTenantId(), concurrentTaskType,
                WecomConstants.SyncTaskStatus.PENDING.getValue(),
                WecomConstants.SyncTaskStatus.RUNNING.getValue());
    }

    private boolean isDirectoryTask(WecomConstants.SyncTaskType taskType) {
        return taskType == WecomConstants.SyncTaskType.INITIAL_FULL
                || taskType == WecomConstants.SyncTaskType.MANUAL_FULL
                || taskType == WecomConstants.SyncTaskType.SCHEDULE_INCREMENTAL
                || taskType == WecomConstants.SyncTaskType.CALLBACK_INCREMENTAL;
    }

    /**
     * 事务提交后才投递线程池，避免Worker读取不到尚未提交的任务。若事务回滚则释放创建锁。
     */
    private void submitAfterCommit(Long syncTaskId, Long tenantId, String lockKey, String lockValue) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            syncWorker.submit(syncTaskId, tenantId, lockKey, lockValue);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                syncWorker.submit(syncTaskId, tenantId, lockKey, lockValue);
            }

            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    RedisUtil.unlock(lockKey, lockValue);
                }
            }
        });
    }

    private WecomOrgBind requireOrgBind(Long orgBindId, Long tenantId) {
        WecomOrgBind bind = orgBindMapper.selectByIdAndTenant(orgBindId, tenantId);
        if (bind == null) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        return bind;
    }

    private Long requireTenantId() {
        Long tenantId = SecurityUtil.getCurrentTenantId();
        if (tenantId == null) {
            throw new ServiceException(WecomErrorCode.CURRENT_TENANT_NOT_FOUND);
        }
        return tenantId;
    }

    private void prepareSystemInsert(WecomSyncTask task) {
        Date now = new Date();
        task.setDeleteFlag(CommonConstants.ZERO);
        task.setCreateBy(CommonConstants.SYSTEM_BY);
        task.setCreateTime(now);
        task.setUpdateBy(CommonConstants.SYSTEM_BY);
        task.setUpdateTime(now);
    }
}
