package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.wecom.client.WecomApiClient;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomCorpAppMapper;
import com.huake.erp.wecom.dao.WecomExternalCustomerRelationMapper;
import com.huake.erp.wecom.dao.WecomOrgBindMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverArchiveMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverDetailMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverOperationLogMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverSuccessorMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverTaskMapper;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomExternalCustomerRelation;
import com.huake.erp.wecom.entity.WecomOrgBind;
import com.huake.erp.wecom.entity.WecomResignationHandoverArchive;
import com.huake.erp.wecom.entity.WecomResignationHandoverDetail;
import com.huake.erp.wecom.entity.WecomResignationHandoverOperationLog;
import com.huake.erp.wecom.entity.WecomResignationHandoverSuccessor;
import com.huake.erp.wecom.entity.WecomResignationHandoverTask;
import com.huake.erp.wecom.security.WecomSecretCipher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 企微离职客户继承异步执行器。
 *
 * <p>任务先按接替人分组并以100个客户为上限提交，再轮询企微最终状态。等待中的任务
 * 使用延迟执行器继续轮询，不占用共享线程池休眠。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomResignationHandoverWorker {

    private static final int TRANSFER_BATCH_SIZE = 100;
    private static final long POLL_DELAY_SECONDS = 30L;
    private static final long WORKER_LOCK_SECONDS = 600L;
    private static final String WORKER_LOCK_PREFIX =
            "wecom:resignation-worker:";
    private static final String ERROR_CODE_TRANSFER_API =
            "WECOM_RESIGNATION_TRANSFER_API_FAILED";
    private static final String ERROR_CODE_TRANSFER_REJECTED =
            "WECOM_RESIGNATION_CUSTOMER_REJECTED";
    private static final String ERROR_CODE_CUSTOMER_LIMIT =
            "WECOM_RESIGNATION_CUSTOMER_LIMIT";
    private static final String ERROR_CODE_OWNER_PENDING =
            "WECOM_RESIGNATION_ERP_RELATION_PENDING";
    private static final String ERROR_CODE_OWNER_FAILED =
            "WECOM_RESIGNATION_ERP_OWNER_FAILED";

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor executor;
    @Resource
    private WecomResignationHandoverTaskMapper taskMapper;
    @Resource
    private WecomResignationHandoverDetailMapper detailMapper;
    @Resource
    private WecomResignationHandoverArchiveMapper handoverArchiveMapper;
    @Resource
    private WecomResignationHandoverSuccessorMapper successorMapper;
    @Resource
    private WecomResignationHandoverOperationLogMapper operationLogMapper;
    @Resource
    private WecomOrgBindMapper orgBindMapper;
    @Resource
    private WecomCorpAppMapper corpAppMapper;
    @Resource
    private WecomExternalCustomerRelationMapper externalCustomerRelationMapper;
    @Resource
    private WecomApiClient wecomApiClient;
    @Resource
    private WecomSecretCipher secretCipher;
    @Resource
    private WecomArchiveFacade archiveFacade;

    /**
     * 将离职继承任务投递到共享线程池。
     */
    public void submit(Long handoverTaskId, Long tenantId) {
        log.info("提交企微离职客户继承任务，handoverTaskId = {}, tenantId = {}", handoverTaskId, tenantId);
        executor.execute(() -> execute(handoverTaskId, tenantId));
    }

    /**
     * 执行或继续轮询单个离职继承任务。
     */
    public void execute(Long handoverTaskId, Long tenantId) {
        String lockKey = WORKER_LOCK_PREFIX + tenantId + ":" + handoverTaskId;
        if (!Boolean.TRUE.equals(RedisUtil.strSetIfAbsent(lockKey, "1", WORKER_LOCK_SECONDS))) {
            log.info("企微离职客户继承任务正在被其他线程或节点处理，handoverTaskId = {}, tenantId = {}", handoverTaskId, tenantId);
            return;
        }
        try {
            executeWithLock(handoverTaskId, tenantId);
        } finally {
            RedisUtil.delete(lockKey);
        }
    }

    private void executeWithLock(Long handoverTaskId, Long tenantId) {
        WecomResignationHandoverTask task = taskMapper.selectByIdForWorker(handoverTaskId, tenantId);
        if (task == null) {
            log.warn("企微离职客户继承任务不存在，handoverTaskId = {}, tenantId = {}", handoverTaskId, tenantId);
            return;
        }
        boolean startedNow = false;
        if (WecomConstants.ResignationTaskStatus.PENDING.getValue().equals(task.getTaskStatus())) {
            Date startTime = new Date();
            int updated = taskMapper.markRunning(
                    task.getHandoverTaskId(), task.getTenantId(),
                    WecomConstants.ResignationTaskStatus.PENDING.getValue(),
                    WecomConstants.ResignationTaskStatus.RUNNING.getValue(),
                    startTime, CommonConstants.SYSTEM_BY);
            if (updated == 0) {
                return;
            }
            task.setTaskStatus(WecomConstants.ResignationTaskStatus.RUNNING.getValue());
            task.setStartTime(task.getStartTime() == null ? startTime : task.getStartTime());
            startedNow = true;
            insertOperationLog(
                    task, WecomConstants.ResignationOperationType.STARTED,
                    null, task.getTaskStatus(),
                    "系统开始执行离职客户继承", startTime);
        } else if (!WecomConstants.ResignationTaskStatus.RUNNING.getValue().equals(task.getTaskStatus())) {
            return;
        }

        try {
            WecomOrgBind orgBind = orgBindMapper.selectByIdAndTenant(task.getOrgBindId(), task.getTenantId());
            if (orgBind == null || !WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(orgBind.getBindStatus())) {
                completeAsFailed(task, "WECOM_ORG_BIND_NOT_ACTIVE", "企微组织绑定未激活");
                return;
            }
            WecomCorpApp app = corpAppMapper.selectByIdAndTenant(orgBind.getCorpAppId(), task.getTenantId());
            if (app == null) {
                completeAsFailed(task, "WECOM_CORP_APP_NOT_FOUND", "企微应用配置不存在");
                return;
            }
            String accessToken = wecomApiClient.getAccessToken(app.getCorpId(), secretCipher.decrypt(app.getSecretCiphertext()));
            submitPendingDetails(task, accessToken);
            pollSubmittedDetails(task, accessToken);
            updateErpOwners(task, orgBind);
            boolean waiting = refreshTaskStatus(task);
            if (waiting) {
                schedulePolling(task.getHandoverTaskId(), task.getTenantId());
            }
        } catch (Exception exception) {
            log.error("企微离职客户继承任务执行异常，handoverTaskId = {}, tenantId = {}, startedNow = {}",
                    task.getHandoverTaskId(), task.getTenantId(),
                    startedNow, exception);
            completeAsFailed(task, ERROR_CODE_TRANSFER_API, truncate(exception.getMessage(), 500));
        }
    }

    /**
     * 将待提交明细按接替人分组，并按企微单次100个客户限制分批提交。
     */
    private void submitPendingDetails(
            WecomResignationHandoverTask task, String accessToken) {
        List<WecomResignationHandoverDetail> pending = detailMapper.selectPendingByTask(task.getHandoverTaskId(), task.getTenantId(), WecomConstants.ResignationTransferStatus.PENDING.getValue());
        Map<String, List<WecomResignationHandoverDetail>> byTakeover =
                pending.stream().collect(Collectors.groupingBy(
                        WecomResignationHandoverDetail::getTakeoverWecomUserId,
                        LinkedHashMap::new, Collectors.toList()));
        for (Map.Entry<String, List<WecomResignationHandoverDetail>> entry
                : byTakeover.entrySet()) {
            List<WecomResignationHandoverDetail> details = entry.getValue();
            for (int from = 0; from < details.size();
                 from += TRANSFER_BATCH_SIZE) {
                List<WecomResignationHandoverDetail> batch = details.subList(from, Math.min(from + TRANSFER_BATCH_SIZE, details.size()));
                submitBatch(task, accessToken, entry.getKey(), batch);
            }
        }
    }

    private void submitBatch(WecomResignationHandoverTask task, String accessToken,
                             String takeoverWecomUserId,
                             List<WecomResignationHandoverDetail> batch) {
        Date now = new Date();
        try {
            Map<String, Object> response =
                    wecomApiClient.transferResignedCustomers(
                            accessToken, task.getHandoverWecomUserId(),
                            takeoverWecomUserId,
                            batch.stream()
                                    .map(WecomResignationHandoverDetail::getExternalUserId)
                                    .toList());
            Map<String, Integer> resultCodes = new LinkedHashMap<>();
            for (Map<String, Object> item : wecomApiClient.list(response, "customer")) {
                String externalUserId = wecomApiClient.asString(item.get("external_userid"));
                if (externalUserId != null) {
                    resultCodes.put(externalUserId, asInteger(item.get("errcode")));
                }
            }
            for (WecomResignationHandoverDetail detail : batch) {
                Integer errcode = resultCodes.get(detail.getExternalUserId());
                if (Integer.valueOf(0).equals(errcode)) {
                    detail.setTransferStatus(WecomConstants.ResignationTransferStatus.SUBMITTED.getValue());
                    detail.setErrorCode(null);
                    detail.setErrorMessage(null);
                } else {
                    detail.setTransferStatus(WecomConstants.ResignationTransferStatus.API_FAILED.getValue());
                    detail.setErrorCode(ERROR_CODE_TRANSFER_API);
                    detail.setErrorMessage("企微未接受该客户的接替请求");
                }
                updateDetail(detail, now);
            }
        } catch (Exception exception) {
            log.error("企微离职客户分批提交失败，handoverTaskId = {}, takeoverInternalUserId = {}, batchSize = {}",
                    task.getHandoverTaskId(),
                    batch.isEmpty() ? null : batch.get(0).getTakeoverInternalUserId(),
                    batch.size(), exception);
            for (WecomResignationHandoverDetail detail : batch) {
                detail.setTransferStatus(WecomConstants.ResignationTransferStatus.API_FAILED.getValue());
                detail.setErrorCode(ERROR_CODE_TRANSFER_API);
                detail.setErrorMessage("企微离职客户接替接口调用失败");
                updateDetail(detail, now);
            }
        }
    }

    /**
     * 按离职成员与接替成员组合分页读取最终接替状态。
     */
    private void pollSubmittedDetails(WecomResignationHandoverTask task, String accessToken) {
        List<WecomResignationHandoverDetail> polling =
                detailMapper.selectPollingByTask(
                        task.getHandoverTaskId(), task.getTenantId(),
                        WecomConstants.ResignationTransferStatus.SUBMITTED.getValue(),
                        WecomConstants.ResignationTransferStatus.WAITING.getValue());
        Map<String, List<WecomResignationHandoverDetail>> byTakeover =
                polling.stream().collect(Collectors.groupingBy(
                        WecomResignationHandoverDetail::getTakeoverWecomUserId,
                        LinkedHashMap::new, Collectors.toList()));
        for (Map.Entry<String, List<WecomResignationHandoverDetail>> entry : byTakeover.entrySet()) {
            pollTakeoverResult(task, accessToken, entry.getKey(), entry.getValue());
        }
    }

    private void pollTakeoverResult(WecomResignationHandoverTask task,
                                    String accessToken,
                                    String takeoverWecomUserId,
                                    List<WecomResignationHandoverDetail> details) {
        Map<String, WecomResignationHandoverDetail> detailsByExternalUserId =
                details.stream().collect(Collectors.toMap(
                        WecomResignationHandoverDetail::getExternalUserId,
                        Function.identity(), (first, ignored) -> first));
        Set<String> returnedExternalUserIds = new LinkedHashSet<>();
        Set<String> cursors = new LinkedHashSet<>();
        String cursor = null;
        try {
            while (true) {
                Map<String, Object> response = wecomApiClient.getResignedTransferResult(
                        accessToken, task.getHandoverWecomUserId(),
                        takeoverWecomUserId, cursor);
                for (Map<String, Object> item : wecomApiClient.list(response, "customer")) {
                    String externalUserId = wecomApiClient.asString(item.get("external_userid"));
                    WecomResignationHandoverDetail detail = detailsByExternalUserId.get(externalUserId);
                    if (detail == null) {
                        continue;
                    }
                    returnedExternalUserIds.add(externalUserId);
                    applyTransferResult(detail, item, new Date());
                }
                String nextCursor = wecomApiClient.asString(response.get("next_cursor"));
                if (nextCursor == null || nextCursor.isBlank()) {
                    break;
                }
                if (!cursors.add(nextCursor)) {
                    throw new IllegalStateException("企微接替结果游标重复");
                }
                cursor = nextCursor;
            }
            Date now = new Date();
            for (WecomResignationHandoverDetail detail : details) {
                if (!returnedExternalUserIds.contains(detail.getExternalUserId())) {
                    detail.setTransferStatus(WecomConstants.ResignationTransferStatus.WAITING.getValue());
                    detail.setErrorCode(null);
                    detail.setErrorMessage(null);
                    updateDetail(detail, now);
                }
            }
        } catch (Exception exception) {
            log.error("查询企微离职客户接替结果失败，handoverTaskId = {}, takeoverInternalUserId = {}",
                    task.getHandoverTaskId(),
                    details.isEmpty() ? null : details.get(0).getTakeoverInternalUserId(),
                    exception);
            Date now = new Date();
            for (WecomResignationHandoverDetail detail : details) {
                detail.setTransferStatus(WecomConstants.ResignationTransferStatus.WAITING.getValue());
                detail.setErrorCode(ERROR_CODE_TRANSFER_API);
                detail.setErrorMessage("企微接替结果暂未获取");
                updateDetail(detail, now);
            }
        }
    }

    private void applyTransferResult(
            WecomResignationHandoverDetail detail,
            Map<String, Object> result, Date now) {
        Integer status = asInteger(result.get("status"));
        if (Integer.valueOf(1).equals(status)) {
            detail.setTransferStatus(WecomConstants.ResignationTransferStatus.SUCCESS.getValue());
            Long takeoverTime = wecomApiClient.asLong(result.get("takeover_time"));
            detail.setTransferTime(takeoverTime == null ? now : new Date(takeoverTime * 1000L));
            detail.setErrorCode(null);
            detail.setErrorMessage(null);
        } else if (Integer.valueOf(2).equals(status)) {
            detail.setTransferStatus(WecomConstants.ResignationTransferStatus.WAITING.getValue());
            detail.setErrorCode(null);
            detail.setErrorMessage(null);
        } else if (Integer.valueOf(3).equals(status)) {
            detail.setTransferStatus(WecomConstants.ResignationTransferStatus.REJECTED.getValue());
            detail.setErrorCode(ERROR_CODE_TRANSFER_REJECTED);
            detail.setErrorMessage("客户拒绝接替");
        } else if (Integer.valueOf(4).equals(status)) {
            detail.setTransferStatus(WecomConstants.ResignationTransferStatus.CUSTOMER_LIMIT.getValue());
            detail.setErrorCode(ERROR_CODE_CUSTOMER_LIMIT);
            detail.setErrorMessage("接替成员客户数量达到企微上限");
        } else {
            detail.setTransferStatus(WecomConstants.ResignationTransferStatus.API_FAILED.getValue());
            detail.setErrorCode(ERROR_CODE_TRANSFER_API);
            detail.setErrorMessage("企微返回未知接替状态");
        }
        updateDetail(detail, now);
    }

    /**
     * 企微接替成功后，按“移除离职人、保留其他人、加入接替人”替换ERP客户分管人。
     */
    private void updateErpOwners(WecomResignationHandoverTask task, WecomOrgBind orgBind) {
        List<WecomResignationHandoverDetail> details = detailMapper.selectByTask(task.getHandoverTaskId(), task.getTenantId());
        for (WecomResignationHandoverDetail detail : details) {
            if (WecomConstants.ResignationErpOwnerStatus.SUCCESS.getValue().equals(detail.getErpOwnerStatus())) {
                continue;
            }
            List<WecomResignationHandoverArchive> archives = handoverArchiveMapper.selectByDetail(detail.getHandoverDetailId(), task.getTenantId());
            if (archives.isEmpty()) {
                detail.setErpOwnerStatus(WecomConstants.ResignationErpOwnerStatus.NONE.getValue());
                detail.setErrorCode(null);
                detail.setErrorMessage(null);
                updateDetail(detail, new Date());
                continue;
            }
            for (WecomResignationHandoverArchive archive : archives) {
                if (WecomConstants.ResignationErpOwnerStatus.SUCCESS.getValue().equals(archive.getErpOwnerStatus())) {
                    continue;
                }
                WecomExternalCustomerRelation relation = archive.getRelationId() == null
                        ? null
                        : externalCustomerRelationMapper.selectByIdAndTenant(
                        archive.getRelationId(), task.getOrgBindId(), task.getTenantId());
                if (relation == null
                        || !WecomConstants.ArchiveType.CUSTOMER.getValue().equals(relation.getArchiveType())
                        || !WecomConstants.ExternalRelationStatus.ACTIVE.getValue().equals(relation.getRelationStatus())
                        || !Objects.equals(archive.getArchiveId(), relation.getArchiveId())
                        || !Objects.equals(detail.getExternalCustomerId(), relation.getExternalCustomerId())) {
                    archive.setErpOwnerStatus(WecomConstants.ResignationErpOwnerStatus.NONE.getValue());
                    archive.setErrorCode(null);
                    archive.setErrorMessage(null);
                    updateArchive(archive, new Date());
                    continue;
                }
                try {
                    boolean replaced = archiveFacade.replaceDepartedOwner(task.getTenantId(), orgBind.getOrgId(),
                            archive.getArchiveId(), task.getHandoverSysUserId(),
                            detail.getTakeoverSysUserId(), CommonConstants.SYSTEM_BY);
                    archive.setErpOwnerStatus(replaced
                            ? WecomConstants.ResignationErpOwnerStatus.SUCCESS.getValue()
                            : WecomConstants.ResignationErpOwnerStatus.NONE.getValue());
                    archive.setErrorCode(null);
                    archive.setErrorMessage(null);
                } catch (Exception exception) {
                    archive.setErpOwnerStatus(WecomConstants.ResignationErpOwnerStatus.FAILED.getValue());
                    archive.setErrorCode(ERROR_CODE_OWNER_FAILED);
                    archive.setErrorMessage("ERP客户分管人替换失败，请检查客户库容和分管人规则");
                    log.error("企微离职客户接替成功后替换ERP分管人失败，handoverTaskId = {}, handoverDetailId = {}, archiveId = {}, takeoverSysUserId = {}",
                            task.getHandoverTaskId(), detail.getHandoverDetailId(),
                            archive.getArchiveId(), detail.getTakeoverSysUserId(), exception);
                }
                updateArchive(archive, new Date());
            }
            boolean pending = archives.stream().anyMatch(item -> WecomConstants.ResignationErpOwnerStatus.PENDING.getValue().equals(item.getErpOwnerStatus()));
            boolean failed = archives.stream().anyMatch(item -> WecomConstants.ResignationErpOwnerStatus.FAILED.getValue().equals(item.getErpOwnerStatus()));
            boolean success = archives.stream().anyMatch(item -> WecomConstants.ResignationErpOwnerStatus.SUCCESS.getValue().equals(item.getErpOwnerStatus()));
            detail.setErpOwnerStatus(pending ? WecomConstants.ResignationErpOwnerStatus.PENDING.getValue()
                    : failed ? WecomConstants.ResignationErpOwnerStatus.FAILED.getValue()
                    : success ? WecomConstants.ResignationErpOwnerStatus.SUCCESS.getValue()
                    : WecomConstants.ResignationErpOwnerStatus.NONE.getValue());
            detail.setErrorCode(failed ? ERROR_CODE_OWNER_FAILED : null);
            detail.setErrorMessage(failed ? "部分ERP客户分管人替换失败，请重试" : null);
            updateDetail(detail, new Date());
        }
    }

    private void updateArchive(WecomResignationHandoverArchive archive, Date now) {
        archive.setUpdateBy(CommonConstants.SYSTEM_BY);
        archive.setUpdateTime(now);
        handoverArchiveMapper.updateArchive(archive);
    }

    /**
     * 汇总明细并更新任务；返回true表示仍需继续轮询企微。
     */
    private boolean refreshTaskStatus(WecomResignationHandoverTask task) {
        List<WecomResignationHandoverDetail> details = detailMapper.selectByTask(task.getHandoverTaskId(), task.getTenantId());
        int successCount = 0;
        int failCount = 0;
        int pendingCount = 0;
        for (WecomResignationHandoverDetail detail : details) {
            if (isTransferPending(detail)) {
                pendingCount++;
            } else if (isTransferFailure(detail)) {
                failCount++;
            } else if (WecomConstants.ResignationTransferStatus.SUCCESS.getValue().equals(detail.getTransferStatus())) {
                if (WecomConstants.ResignationErpOwnerStatus.SUCCESS.getValue().equals(detail.getErpOwnerStatus())
                        || WecomConstants.ResignationErpOwnerStatus.NONE.getValue().equals(detail.getErpOwnerStatus())) {
                    successCount++;
                } else if (WecomConstants.ResignationErpOwnerStatus.FAILED.getValue().equals(detail.getErpOwnerStatus())) {
                    failCount++;
                } else {
                    pendingCount++;
                }
            }
        }

        Integer beforeStatus = task.getTaskStatus();
        Integer afterStatus;
        if (details.stream().anyMatch(this::isTransferPending)) {
            afterStatus = WecomConstants.ResignationTaskStatus.RUNNING.getValue();
        } else if (successCount == details.size()) {
            afterStatus = WecomConstants.ResignationTaskStatus.SUCCESS.getValue();
        } else if (successCount == 0 && pendingCount == 0) {
            afterStatus = WecomConstants.ResignationTaskStatus.FAILED.getValue();
        } else {
            afterStatus = WecomConstants.ResignationTaskStatus.PARTIAL.getValue();
        }
        Date now = new Date();
        task.setTaskStatus(afterStatus);
        task.setTotalCount(details.size());
        task.setSuccessCount(successCount);
        task.setFailCount(failCount);
        task.setPendingCount(pendingCount);
        task.setFinishTime(WecomConstants.ResignationTaskStatus.RUNNING.getValue().equals(afterStatus) ? null : now);
        task.setLastErrorCode(failCount > 0 ? ERROR_CODE_TRANSFER_API : null);
        task.setLastErrorMessage(failCount > 0 ? "部分客户接替或ERP分管人处理失败" : null);
        task.setUpdateBy(CommonConstants.SYSTEM_BY);
        task.setUpdateTime(now);
        taskMapper.updateTask(task);

        if (!WecomConstants.ResignationTaskStatus.RUNNING.getValue()
                .equals(afterStatus)) {
            WecomConstants.ResignationOperationType operationType =
                    WecomConstants.ResignationTaskStatus.SUCCESS.getValue().equals(afterStatus)
                            ? WecomConstants.ResignationOperationType.COMPLETED
                            : WecomConstants.ResignationTaskStatus.PARTIAL.getValue().equals(afterStatus)
                            ? WecomConstants.ResignationOperationType.PARTIAL
                            : WecomConstants.ResignationOperationType.FAILED;
            insertOperationLog(task, operationType,
                    beforeStatus, afterStatus,
                    task.getLastErrorMessage() == null
                            ? "离职客户继承执行完成"
                            : task.getLastErrorMessage(),
                    now);
        }
        return WecomConstants.ResignationTaskStatus.RUNNING.getValue().equals(afterStatus);
    }

    private void completeAsFailed(WecomResignationHandoverTask task,
                                  String errorCode, String errorMessage) {
        Date now = new Date();
        for (WecomResignationHandoverDetail detail
                : detailMapper.selectByTask(task.getHandoverTaskId(), task.getTenantId())) {
            if (!isTransferPending(detail)) {
                continue;
            }
            detail.setTransferStatus(WecomConstants.ResignationTransferStatus.API_FAILED.getValue());
            detail.setErrorCode(errorCode);
            detail.setErrorMessage(truncate(errorMessage, 500));
            updateDetail(detail, now);
        }
        refreshTaskStatus(task);
    }

    private void schedulePolling(Long handoverTaskId, Long tenantId) {
        CompletableFuture.runAsync(
                () -> execute(handoverTaskId, tenantId),
                CompletableFuture.delayedExecutor(
                        POLL_DELAY_SECONDS, TimeUnit.SECONDS, executor));
    }

    private void updateDetail(WecomResignationHandoverDetail detail, Date updateTime) {
        detail.setUpdateBy(CommonConstants.SYSTEM_BY);
        detail.setUpdateTime(updateTime);
        detailMapper.updateDetail(detail);
    }

    private boolean isTransferPending(WecomResignationHandoverDetail detail) {
        return WecomConstants.ResignationTransferStatus.PENDING.getValue()
                .equals(detail.getTransferStatus())
                || WecomConstants.ResignationTransferStatus.SUBMITTED.getValue()
                .equals(detail.getTransferStatus())
                || WecomConstants.ResignationTransferStatus.WAITING.getValue()
                .equals(detail.getTransferStatus());
    }

    private boolean isTransferFailure(WecomResignationHandoverDetail detail) {
        return WecomConstants.ResignationTransferStatus.REJECTED.getValue()
                .equals(detail.getTransferStatus())
                || WecomConstants.ResignationTransferStatus.CUSTOMER_LIMIT
                .getValue().equals(detail.getTransferStatus())
                || WecomConstants.ResignationTransferStatus.API_FAILED
                .getValue().equals(detail.getTransferStatus());
    }

    private void insertOperationLog(WecomResignationHandoverTask task,
                                    WecomConstants.ResignationOperationType operationType,
                                    Integer beforeStatus, Integer afterStatus,
                                    String operationMessage, Date operationTime) {
        List<WecomResignationHandoverSuccessor> successors = successorMapper.selectByTask(task.getHandoverTaskId(), task.getTenantId());
        WecomResignationHandoverOperationLog operationLog = new WecomResignationHandoverOperationLog();
        operationLog.setOperationLogId(IdWorker.getId());
        operationLog.setHandoverTaskId(task.getHandoverTaskId());
        operationLog.setOrgBindId(task.getOrgBindId());
        operationLog.setOperationType(operationType.getValue());
        operationLog.setOperatorType(WecomConstants.ResignationOperatorType.SYSTEM.getValue());
        operationLog.setOperatorUserId(CommonConstants.SYSTEM_BY);
        operationLog.setOperatorUserName("系统");
        operationLog.setHandoverInternalUserId(task.getHandoverInternalUserId());
        operationLog.setHandoverUserName(task.getHandoverUserName());
        operationLog.setTakeoverUserSummary(successors.stream()
                .map(WecomResignationHandoverSuccessor::getTakeoverUserName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(",")));
        operationLog.setBeforeStatus(beforeStatus);
        operationLog.setAfterStatus(afterStatus);
        operationLog.setTotalCount(task.getTotalCount());
        operationLog.setSuccessCount(task.getSuccessCount());
        operationLog.setFailCount(task.getFailCount());
        operationLog.setPendingCount(task.getPendingCount());
        operationLog.setOperationMessage(truncate(operationMessage, 500));
        operationLog.setOperationTime(operationTime);
        operationLog.setDeleteFlag(CommonConstants.ZERO);
        operationLog.setTenantId(task.getTenantId());
        operationLog.setCreateBy(CommonConstants.SYSTEM_BY);
        operationLog.setCreateTime(operationTime);
        operationLog.setUpdateBy(CommonConstants.SYSTEM_BY);
        operationLog.setUpdateTime(operationTime);
        operationLogMapper.insertOperationLog(operationLog);
    }

    private Integer asInteger(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number number
                ? number.intValue()
                : Integer.parseInt(String.valueOf(value));
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return "未知错误";
        }
        return value.length() <= maxLength
                ? value : value.substring(0, maxLength);
    }
}
