package com.huake.erp.mail.service;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.dao.MailSingleShowDetailMapper;
import com.huake.erp.mail.dao.MailSingleShowTaskChangeMapper;
import com.huake.erp.mail.dao.MailSingleShowTaskMapper;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailSingleShowDailyQuota;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.entity.MailSingleShowTaskChange;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.util.MassSingleShowHashUtil;
import com.huake.erp.mail.util.MassSingleShowTimeUtil;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSingleShowQuotaVo;
import com.huake.erp.mail.vo.send.MassSingleShowAcceptanceVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskCancelVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskMutationResultVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskUpdateVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskVo;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class MailSingleShowTaskService {
    @Resource
    private MailSingleShowTaskMapper taskMapper;
    @Resource
    private MailInfoMapper mailInfoMapper;
    @Resource
    private MailSingleShowDetailMapper detailMapper;
    @Resource
    private MailSingleShowTaskChangeMapper changeMapper;
    @Resource
    private MailSingleShowDetailService detailService;
    @Resource
    private MailSingleShowQuotaService quotaService;
    @Resource
    private MailSingleShowIntervalService intervalService;
    @Resource
    private MailSenderFingerprintService fingerprintService;
    @Resource
    private MailAccountInfoService accountInfoService;
    @Resource
    private MailSendInfoService mailSendInfoService;
    @Resource
    private MailTimedRecordService timedRecordService;

    @Value("${mail.mass-single-show.accept-enabled:true}")
    private boolean acceptEnabled;

    @Transactional(rollbackFor = Exception.class)
    public MassSingleShowAcceptanceVo accept(Long mailId, MailSendContentVo content, MailAccountVo account,
                                             SecurityUserInfo user, boolean requireExistingMail) {
        if (CharSequenceUtil.isBlank(content.getRequestId()) || content.getRequestId().trim().length() > 64) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_REQUEST_ID_REQUIRED);
        }
        assertAccountContext(account, user);
        MailAccountInfo activeAccount = accountInfoService.lockActiveAccount(account.getAccountId(),
                user.getTenantId(), user.getOrgId());
        if (activeAccount == null || !Objects.equals(activeAccount.getTenantId(), user.getTenantId())
                || !Objects.equals(activeAccount.getOrgId(), user.getOrgId())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_FORBIDDEN);
        }
        MailInfo existingMail = mailInfoMapper.selectMailByIdForUpdate(mailId);
        if (existingMail != null && (!Objects.equals(existingMail.getTenantId(), user.getTenantId())
                || !Objects.equals(existingMail.getOrgId(), user.getOrgId())
                || !Objects.equals(existingMail.getAccountId(), account.getAccountId()))) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_FORBIDDEN);
        }
        String requestId = content.getRequestId().trim();
        String requestHash = acceptanceRequestHash(content, account);
        MailSingleShowTask existing = taskMapper.selectByRequestIdForUpdate(user.getTenantId(), user.getOrgId(),
                account.getAccountId(), requestId);
        if (existing != null) {
            if (requireExistingMail && !Objects.equals(existing.getMailId(), mailId)) {
                throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_IDEMPOTENCY_CONFLICT);
            }
            assertSameAcceptance(existing, requestHash);
            return acceptanceVo(existing, true);
        }
        if (!acceptEnabled) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_NOT_EDITABLE);
        }
        if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), activeAccount.getAccountStatus())
                || !Boolean.TRUE.equals(activeAccount.getServerSyncSwitch())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_UNAVAILABLE);
        }
        if (requireExistingMail && existingMail == null) {
            throw new ServiceException(MailErrorCode.CAN_NOT_SAVE_DEL_DRAFT_MAIL);
        }
        if (existingMail != null && (NormalDeleteEnum.DELETED.getKey().equals(existingMail.getDeleteFlag())
                || Boolean.TRUE.equals(existingMail.getIsDeprecated())
                || Boolean.TRUE.equals(existingMail.getIsRecycle()))) {
            throw new ServiceException(MailErrorCode.CAN_NOT_SAVE_DEL_DRAFT_MAIL);
        }
        if (existingMail != null
                && MailSendStatusEnum.SUCCESS.getKey().equals(existingMail.getSendStatus())) {
            throw new ServiceException(MailErrorCode.MAIL_DRAFT_HAS_SEND);
        }
        AcceptanceContext context = acceptanceContext(content, account);

        MailSingleShowIntervalService.IntervalSnapshot interval = context.scheduled
                ? null : intervalService.load(user.getTenantId(), user.getOrgId());
        MailSingleShowTask cancelledTask = taskMapper.selectByMailIdForUpdate(mailId);
        if (cancelledTask != null && (!Objects.equals(cancelledTask.getTenantId(), user.getTenantId())
                || !Objects.equals(cancelledTask.getOrgId(), user.getOrgId())
                || !Objects.equals(cancelledTask.getAccountId(), account.getAccountId()))) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_FORBIDDEN);
        }
        if (cancelledTask != null
                && !MassSingleShowConstants.TASK_CANCELLED.equals(cancelledTask.getTaskState())) {
            return replaceBeforeStart(cancelledTask, content, context, interval, activeAccount, user,
                    requestId, requestHash);
        }
        boolean rearming = cancelledTask != null;
        MailSingleShowTask task = rearming ? cancelledTask : new MailSingleShowTask();
        Long previousVersion = rearming ? task.getVersion() : null;
        task.setTaskId(rearming ? task.getTaskId() : IdWorker.getId());
        task.setMailId(mailId);
        task.setTenantId(user.getTenantId());
        task.setOrgId(user.getOrgId());
        task.setAccountId(account.getAccountId());
        task.setSubmitUserId(user.getUserId());
        task.setRequestId(requestId);
        task.setRequestPayloadHash(context.hash);
        task.setTaskMode(context.scheduled ? MassSingleShowConstants.MODE_SCHEDULED
                : MassSingleShowConstants.MODE_IMMEDIATE);
        task.setQuotaDate(context.quotaDate);
        task.setPlannedStartAt(context.plannedStartAt);
        task.setActualActivatedAt(context.scheduled ? null : new Date());
        task.setRecipientCount(context.recipients.size());
        task.setQuotaState(context.scheduled ? MassSingleShowConstants.QUOTA_RESERVED
                : MassSingleShowConstants.QUOTA_CONSUMED);
        task.setTaskState(context.scheduled ? MassSingleShowConstants.TASK_WAITING_START
                : MassSingleShowConstants.TASK_READY);
        task.setVersion(rearming ? previousVersion + 1 : 0L);
        task.setCurrentRevision(rearming ? task.getCurrentRevision() + 1 : 1);
        task.setMinIntervalSeconds(interval == null ? null : interval.getMinSeconds());
        task.setMaxIntervalSeconds(interval == null ? null : interval.getMaxSeconds());
        task.setQuotaSubjectKey(fingerprintService.quotaSubjectKey(activeAccount));
        task.setSenderFingerprint(fingerprintService.quotaSubjectKey(activeAccount));
        task.setProjectionPending(true);

        if (rearming) {
            if (taskMapper.rearmCancelled(task, previousVersion) != 1) {
                throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
            }
        } else if (taskMapper.insertIgnore(task) != 1) {
            existing = taskMapper.selectByRequestIdForUpdate(user.getTenantId(), user.getOrgId(),
                    account.getAccountId(), requestId);
            if (existing == null) {
                throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_IDEMPOTENCY_CONFLICT);
            }
            assertSameAcceptance(existing, context.hash);
            return acceptanceVo(existing, true);
        }

        MailSingleShowDailyQuota quota = context.scheduled
                ? quotaService.reserve(task, context.recipients.size())
                : quotaService.consume(task, context.recipients.size());

        content.setTos(new LinkedHashSet<>(context.recipients.values()));
        content.setCcs(new LinkedHashSet<>());
        content.setBccs(new LinkedHashSet<>());
        detailService.saveBatch(buildDetails(task, context.recipients, !context.scheduled));
        int remaining = quota.getDailyLimit() - quota.getReservedCount() - quota.getConsumedCount();
        return new MassSingleShowAcceptanceVo(task.getTaskId(), task.getMailId(), task.getQuotaDate(),
                task.getRecipientCount(), remaining, task.getTaskState(), task.getVersion(), false);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean activate(Long taskId, Long expectedVersion) {
        MailSingleShowTask task = taskMapper.selectByIdForUpdate(taskId);
        if (task == null || !Objects.equals(task.getVersion(), expectedVersion)
                || !MassSingleShowConstants.TASK_WAITING_START.equals(task.getTaskState())
                || task.getActualActivatedAt() != null || task.getPlannedStartAt().after(new Date())) {
            return false;
        }
        LocalDate today = MassSingleShowTimeUtil.today();
        if (!today.equals(task.getQuotaDate())) {
            if (task.getQuotaDate().isAfter(today)) {
                return false;
            }
            quotaService.releaseReservation(task);
            String reason = "定时任务未在预约额度日期内开始，已停止发送；请改期、修改名单或取消";
            if (taskMapper.blockExpiredReservation(taskId, expectedVersion, reason) != 1) {
                throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
            }
            log.warn("block overdue mass single show task taskId={} quotaDate={} today={}",
                    taskId, task.getQuotaDate(), today);
            return false;
        }
        MailSingleShowIntervalService.IntervalSnapshot interval = intervalService.load(task.getTenantId(), task.getOrgId());
        quotaService.activate(task);
        String fingerprint = task.getSenderFingerprint();
        if (CharSequenceUtil.isBlank(fingerprint)) {
            try {
                fingerprint = fingerprintService.fingerprint(accountInfoService.getAccountCacheById(task.getAccountId()));
            } catch (Exception e) {
                fingerprint = MassSingleShowHashUtil.sha256("missing-account:" + task.getTenantId() + ":"
                        + task.getOrgId() + ":" + task.getAccountId());
            }
        }
        if (taskMapper.activate(taskId, expectedVersion, interval.getMinSeconds(), interval.getMaxSeconds(),
                fingerprint) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        detailMapper.makeFirstDue(taskId, task.getCurrentRevision());
        return true;
    }

    public List<MailSingleShowTask> findDueActivation(int limit) {
        return taskMapper.selectDueActivation(limit);
    }

    public MailSingleShowQuotaVo queryQuota(Long accountId, LocalDate quotaDate) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MailAccountVo account = accountInfoService.getAccountCacheById(accountId);
        assertAccountContext(account, user);
        LocalDate targetDate = quotaDate == null ? MassSingleShowTimeUtil.today() : quotaDate;
        return quotaService.query(user.getTenantId(), user.getOrgId(), accountId,
                fingerprintService.quotaSubjectKey(account), targetDate);
    }

    @Transactional(rollbackFor = Exception.class)
    public MassSingleShowTaskMutationResultVo updateTask(Long taskId, MassSingleShowTaskUpdateVo request) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MailSingleShowTask snapshot = taskMapper.selectById(taskId);
        assertTaskContext(snapshot, user);
        MailInfo lockedMail = mailInfoMapper.selectMailByIdForUpdate(snapshot.getMailId());
        if (lockedMail == null) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        MailSingleShowTask task = taskMapper.selectByIdForUpdate(taskId);
        if (task == null || !Objects.equals(snapshot.getMailId(), task.getMailId())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        String requestHash = MassSingleShowHashUtil.sha256(JSONUtil.toJsonStr(request));
        MailSingleShowTaskChange previous = changeMapper.selectByOperationForUpdate(taskId,
                request.getOperationId());
        if (previous != null) {
            assertSameOperation(previous, requestHash);
            return JSONUtil.toBean(previous.getResponseSnapshot(), MassSingleShowTaskMutationResultVo.class);
        }
        assertEditable(task, user);
        assertExpectedVersion(task, request.getExpectedVersion());

        Date plannedStartAt = request.getPlannedStartAt() == null ? task.getPlannedStartAt()
                : request.getPlannedStartAt();
        if (plannedStartAt == null || !plannedStartAt.after(new Date())) {
            throw new ServiceException(MailErrorCode.MAIL_TIME_NOT_INVALID);
        }
        LocalDate newQuotaDate = MassSingleShowTimeUtil.quotaDate(plannedStartAt);

        LinkedHashMap<String, String> recipients = request.getRecipients() == null
                ? currentRecipients(task) : MassSingleShowHashUtil.normalizeRecipients(request.getRecipients());
        validateRecipients(recipients);
        boolean oldReserved = MassSingleShowConstants.QUOTA_RESERVED.equals(task.getQuotaState());
        MailSingleShowQuotaService.QuotaMutationResult quotaResult = quotaService.moveReservation(
                task, oldReserved, newQuotaDate, recipients.size());

        int oldRevision = task.getCurrentRevision();
        int newRevision = request.getRecipients() == null ? oldRevision : oldRevision + 1;
        if (request.getRecipients() != null) {
            detailMapper.replaceRevision(taskId, oldRevision, MassSingleShowConstants.DETAIL_REPLACED);
            MailSingleShowTask revised = copyForRevision(task, newRevision, recipients.size(), plannedStartAt,
                    newQuotaDate);
            detailService.saveBatch(buildDetails(revised, recipients, false));
        }

        MailSingleShowTask taskUpdate = copyForRevision(task, newRevision, recipients.size(), plannedStartAt,
                newQuotaDate);
        taskUpdate.setVersion(task.getVersion());
        taskUpdate.setTaskState(MassSingleShowConstants.TASK_WAITING_START);
        taskUpdate.setQuotaState(MassSingleShowConstants.QUOTA_RESERVED);
        taskUpdate.setModifiedBy(user.getUserId());
        if (taskMapper.updateBeforeStart(taskUpdate) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        updateProjections(task, plannedStartAt, recipients.values(), request.getUtcZoneCode(),
                request.getZoneSendTime());

        MassSingleShowTaskMutationResultVo response = new MassSingleShowTaskMutationResultVo();
        response.setTaskId(taskId);
        response.setTaskState(MassSingleShowConstants.TASK_WAITING_START);
        response.setTaskVersion(task.getVersion() + 1);
        response.setOldQuotaDate(task.getQuotaDate());
        response.setNewQuotaDate(newQuotaDate);
        response.setOldRecipientCount(task.getRecipientCount());
        response.setNewRecipientCount(recipients.size());
        response.setReleasedCount(0);
        response.setOldDateRemainingCount(quotaResult.getOldQuota().getRemainingCount());
        response.setNewDateRemainingCount(quotaResult.getNewQuota().getRemainingCount());
        saveChange(newChange(task, request.getOperationId(), user.getUserId(), "UPDATE", requestHash,
                newRevision, newQuotaDate, recipients.size()), response);
        return response;
    }

    @Transactional(rollbackFor = Exception.class)
    public MassSingleShowTaskMutationResultVo cancelTask(Long taskId, MassSingleShowTaskCancelVo request) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MailSingleShowTask snapshot = taskMapper.selectById(taskId);
        assertTaskTenantOrg(snapshot, user);
        MailInfo lockedMail = mailInfoMapper.selectMailByIdForUpdate(snapshot.getMailId());
        if (lockedMail == null) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        MailSingleShowTask task = taskMapper.selectByIdForUpdate(taskId);
        if (task == null || !Objects.equals(snapshot.getMailId(), task.getMailId())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        String requestHash = MassSingleShowHashUtil.sha256(JSONUtil.toJsonStr(request));
        MailSingleShowTaskChange previous = changeMapper.selectByOperationForUpdate(taskId,
                request.getOperationId());
        if (previous != null) {
            assertSameOperation(previous, requestHash);
            return JSONUtil.toBean(previous.getResponseSnapshot(), MassSingleShowTaskMutationResultVo.class);
        }
        assertEditable(task, user);
        assertExpectedVersion(task, request.getExpectedVersion());

        int released = 0;
        MailSingleShowQuotaVo quota;
        String quotaState;
        if (MassSingleShowConstants.QUOTA_RESERVED.equals(task.getQuotaState())) {
            quota = quotaService.releaseReservation(task);
            released = task.getRecipientCount();
            quotaState = MassSingleShowConstants.QUOTA_RELEASED;
        } else {
            quota = quotaService.query(task);
            quotaState = MassSingleShowConstants.QUOTA_UNRESERVED;
        }
        if (taskMapper.cancelBeforeStart(taskId, task.getVersion(), quotaState, user.getUserId()) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        detailMapper.replaceRevision(taskId, task.getCurrentRevision(), MassSingleShowConstants.DETAIL_CANCELLED);
        timedRecordService.cancelMassSingleShowProjection(task.getMailId());
        mailInfoMapper.resetMassSingleShowToDraft(task.getMailId());

        MassSingleShowTaskMutationResultVo response = new MassSingleShowTaskMutationResultVo();
        response.setTaskId(taskId);
        response.setTaskState(MassSingleShowConstants.TASK_CANCELLED);
        response.setTaskVersion(task.getVersion() + 1);
        response.setOldQuotaDate(task.getQuotaDate());
        response.setNewQuotaDate(task.getQuotaDate());
        response.setOldRecipientCount(task.getRecipientCount());
        response.setNewRecipientCount(0);
        response.setReleasedCount(released);
        response.setOldDateRemainingCount(quota.getRemainingCount());
        response.setNewDateRemainingCount(quota.getRemainingCount());
        saveChange(newChange(task, request.getOperationId(), user.getUserId(), "CANCEL", requestHash,
                task.getCurrentRevision(), task.getQuotaDate(), 0), response);
        return response;
    }

    public MassSingleShowTaskVo getTask(Long taskId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MailSingleShowTask task = taskMapper.selectById(taskId);
        assertTaskContext(task, user);
        MailSingleShowQuotaVo quota = quotaService.query(task);
        MassSingleShowTaskVo vo = new MassSingleShowTaskVo();
        vo.setTaskId(task.getTaskId());
        vo.setMailId(task.getMailId());
        vo.setAccountId(task.getAccountId());
        vo.setTaskMode(task.getTaskMode());
        vo.setTaskState(task.getTaskState());
        vo.setQuotaState(task.getQuotaState());
        vo.setTaskVersion(task.getVersion());
        vo.setQuotaDate(task.getQuotaDate());
        vo.setPlannedStartAt(task.getPlannedStartAt());
        vo.setRecipientCount(task.getRecipientCount());
        vo.setSuccessCount(task.getSuccessCount());
        vo.setFailedCount(task.getFailedCount());
        vo.setUnknownCount(task.getUnknownCount());
        boolean editable = task.getActualActivatedAt() == null
                && (MassSingleShowConstants.TASK_WAITING_START.equals(task.getTaskState())
                || MassSingleShowConstants.TASK_BLOCKED_REVIEW.equals(task.getTaskState()));
        vo.setEditable(editable);
        vo.setSameDayEditableLimit(quota.getRemainingCount()
                + (MassSingleShowConstants.QUOTA_RESERVED.equals(task.getQuotaState())
                ? task.getRecipientCount() : 0));
        List<MailSingleShowDetail> details = detailMapper.listCurrentByTask(taskId, task.getCurrentRevision());
        vo.setDetails(details);
        vo.setRecipients(details.stream().map(MailSingleShowDetail::getRecipient).collect(java.util.stream.Collectors.toList()));
        return vo;
    }

    public MailSingleShowTask getByMailId(Long mailId) {
        return taskMapper.selectByMailId(mailId);
    }

    public MailSingleShowTask getById(Long taskId) {
        return taskMapper.selectById(taskId);
    }

    public void refreshAggregate(Long taskId, String lastError) {
        MailSingleShowTask task = taskMapper.selectById(taskId);
        if (task == null) {
            return;
        }
        int success = detailMapper.countTaskState(taskId, task.getCurrentRevision(),
                MassSingleShowConstants.DETAIL_SUCCESS);
        int failed = detailMapper.countTaskState(taskId, task.getCurrentRevision(),
                MassSingleShowConstants.DETAIL_FAILED);
        int unknown = detailMapper.countTaskState(taskId, task.getCurrentRevision(),
                MassSingleShowConstants.DETAIL_UNKNOWN);
        int finished = success + failed + unknown;
        String state;
        if (finished < task.getRecipientCount()) {
            state = MassSingleShowConstants.TASK_SENDING;
        } else if (unknown > 0) {
            state = MassSingleShowConstants.TASK_UNKNOWN;
        } else if (success == task.getRecipientCount()) {
            state = MassSingleShowConstants.TASK_COMPLETED;
        } else if (success > 0) {
            state = MassSingleShowConstants.TASK_PARTIAL_FAILED;
        } else {
            state = MassSingleShowConstants.TASK_FAILED;
        }
        taskMapper.updateAggregate(taskId, state, success, failed, unknown, lastError,
                finished == 0 ? null : new Date());
    }

    public List<Long> findProjectionRepairTaskIds(int limit) {
        return taskMapper.selectProjectionRepairTaskIds(limit);
    }

    public void markProjectionRefreshed(Long taskId) {
        taskMapper.markProjectionRefreshed(taskId);
    }

    private AcceptanceContext acceptanceContext(MailSendContentVo content, MailAccountVo account) {
        LinkedHashMap<String, String> recipients = MassSingleShowHashUtil.normalizeRecipients(content.getTos());
        validateRecipients(recipients);
        boolean scheduled = Boolean.TRUE.equals(content.getIsTimed());
        Date planned = scheduled ? content.getSendTime() : new Date();
        if (scheduled && (planned == null || !planned.after(new Date()))) {
            throw new ServiceException(planned == null ? MailErrorCode.MAIL_TIME_CANNOT_NULL
                    : MailErrorCode.MAIL_TIME_NOT_INVALID);
        }
        LocalDate date = scheduled ? MassSingleShowTimeUtil.quotaDate(planned) : MassSingleShowTimeUtil.today();
        String mode = scheduled ? MassSingleShowConstants.MODE_SCHEDULED : MassSingleShowConstants.MODE_IMMEDIATE;
        String hash = MassSingleShowHashUtil.acceptanceHash(account.getAccountId(), mode,
                scheduled ? planned : null, content);
        return new AcceptanceContext(scheduled, planned, date, recipients, hash);
    }

    private String acceptanceRequestHash(MailSendContentVo content, MailAccountVo account) {
        LinkedHashMap<String, String> recipients = MassSingleShowHashUtil.normalizeRecipients(content.getTos());
        validateRecipients(recipients);
        boolean scheduled = Boolean.TRUE.equals(content.getIsTimed());
        String mode = scheduled ? MassSingleShowConstants.MODE_SCHEDULED : MassSingleShowConstants.MODE_IMMEDIATE;
        Date planned = scheduled ? content.getSendTime() : null;
        // 回放只校验原始请求内容，不重复校验“定时时间必须在未来”。
        return MassSingleShowHashUtil.acceptanceHash(account.getAccountId(), mode, planned, content);
    }

    private void validateRecipients(LinkedHashMap<String, String> recipients) {
        if (recipients.isEmpty()) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_RECIPIENTS_EMPTY);
        }
        if (recipients.size() > MassSingleShowConstants.DAILY_LIMIT) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_EXCEED_LIMIT);
        }
    }

    private List<MailSingleShowDetail> buildDetails(MailSingleShowTask task,
                                                    LinkedHashMap<String, String> recipients,
                                                    boolean firstDueNow) {
        List<MailSingleShowDetail> details = new ArrayList<>(recipients.size());
        Date now = new Date();
        int sequence = 0;
        for (java.util.Map.Entry<String, String> entry : recipients.entrySet()) {
            sequence++;
            MailSingleShowDetail detail = new MailSingleShowDetail();
            detail.setId(IdWorker.getId());
            detail.setMailId(task.getMailId());
            detail.setTaskId(task.getTaskId());
            detail.setRevisionNo(task.getCurrentRevision());
            detail.setSequenceNo(sequence);
            detail.setAccountId(task.getAccountId());
            detail.setRecipient(entry.getValue());
            detail.setNormalizedRecipient(entry.getKey());
            detail.setSendStatus(MailSendStatusEnum.UN_SEND.getKey());
            detail.setState(MassSingleShowConstants.DETAIL_PENDING);
            detail.setFenceVersion(0L);
            detail.setNextSendAt(firstDueNow && sequence == 1 ? now : null);
            detail.setRetryCount(0);
            detail.setOverloadDeferCount(0);
            detail.setTenantId(task.getTenantId());
            detail.setOrgId(task.getOrgId());
            detail.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            detail.setCreateTime(now);
            detail.setUpdateTime(now);
            details.add(detail);
        }
        return details;
    }

    private MailSingleShowTask copyForRevision(MailSingleShowTask task, int revision, int count,
                                               Date planned, LocalDate quotaDate) {
        MailSingleShowTask copy = new MailSingleShowTask();
        copy.setTaskId(task.getTaskId());
        copy.setMailId(task.getMailId());
        copy.setTenantId(task.getTenantId());
        copy.setOrgId(task.getOrgId());
        copy.setAccountId(task.getAccountId());
        copy.setQuotaSubjectKey(task.getQuotaSubjectKey());
        copy.setSenderFingerprint(task.getSenderFingerprint());
        copy.setCurrentRevision(revision);
        copy.setRecipientCount(count);
        copy.setPlannedStartAt(planned);
        copy.setQuotaDate(quotaDate);
        return copy;
    }

    private LinkedHashMap<String, String> currentRecipients(MailSingleShowTask task) {
        LinkedHashMap<String, String> result = new LinkedHashMap<>();
        for (MailSingleShowDetail detail : detailMapper.listCurrentByTask(task.getTaskId(), task.getCurrentRevision())) {
            result.put(detail.getNormalizedRecipient(), detail.getRecipient());
        }
        return result;
    }

    private MassSingleShowAcceptanceVo replaceBeforeStart(MailSingleShowTask task,
                                                           MailSendContentVo content,
                                                           AcceptanceContext context,
                                                           MailSingleShowIntervalService.IntervalSnapshot interval,
                                                           MailAccountInfo activeAccount,
                                                           SecurityUserInfo user,
                                                           String requestId,
                                                           String requestHash) {
        if (!Objects.equals(content.getMassSingleShowTaskId(), task.getTaskId())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_IDEMPOTENCY_CONFLICT);
        }
        assertEditable(task, user);
        assertExpectedVersion(task, content.getMassSingleShowTaskVersion());

        long expectedVersion = task.getVersion();
        int oldRevision = task.getCurrentRevision();
        boolean oldReserved = MassSingleShowConstants.QUOTA_RESERVED.equals(task.getQuotaState());
        MailSingleShowQuotaService.QuotaMutationResult quotaResult = quotaService.moveReservation(
                task, oldReserved, context.quotaDate, context.recipients.size());
        int remaining = quotaResult.getNewQuota().getRemainingCount();
        if (!context.scheduled) {
            task.setQuotaDate(context.quotaDate);
            task.setRecipientCount(context.recipients.size());
            quotaService.activate(task);
        }

        detailMapper.replaceRevision(task.getTaskId(), oldRevision, MassSingleShowConstants.DETAIL_REPLACED);
        task.setSubmitUserId(user.getUserId());
        task.setRequestId(requestId);
        task.setRequestPayloadHash(requestHash);
        task.setTaskMode(context.scheduled ? MassSingleShowConstants.MODE_SCHEDULED
                : MassSingleShowConstants.MODE_IMMEDIATE);
        task.setQuotaDate(context.quotaDate);
        task.setPlannedStartAt(context.plannedStartAt);
        task.setActualActivatedAt(context.scheduled ? null : new Date());
        task.setRecipientCount(context.recipients.size());
        task.setQuotaState(context.scheduled ? MassSingleShowConstants.QUOTA_RESERVED
                : MassSingleShowConstants.QUOTA_CONSUMED);
        task.setTaskState(context.scheduled ? MassSingleShowConstants.TASK_WAITING_START
                : MassSingleShowConstants.TASK_READY);
        task.setCurrentRevision(oldRevision + 1);
        task.setMinIntervalSeconds(interval == null ? null : interval.getMinSeconds());
        task.setMaxIntervalSeconds(interval == null ? null : interval.getMaxSeconds());
        task.setQuotaSubjectKey(fingerprintService.quotaSubjectKey(activeAccount));
        task.setSenderFingerprint(fingerprintService.quotaSubjectKey(activeAccount));
        task.setProjectionPending(true);
        if (taskMapper.replaceBeforeStart(task, expectedVersion) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        task.setVersion(expectedVersion + 1);

        content.setTos(new LinkedHashSet<>(context.recipients.values()));
        content.setCcs(new LinkedHashSet<>());
        content.setBccs(new LinkedHashSet<>());
        detailService.saveBatch(buildDetails(task, context.recipients, !context.scheduled));
        return new MassSingleShowAcceptanceVo(task.getTaskId(), task.getMailId(), task.getQuotaDate(),
                task.getRecipientCount(), remaining, task.getTaskState(), task.getVersion(), false);
    }

    private void updateProjections(MailSingleShowTask task, Date plannedStartAt,
                                   java.util.Collection<String> recipients,
                                   String utcZoneCode, Date zoneSendTime) {
        mailSendInfoService.updateMassSingleShowRecipients(task.getMailId(), recipients);
        timedRecordService.updateMassSingleShowProjection(task.getMailId(), plannedStartAt,
                utcZoneCode, zoneSendTime);
    }

    private MailSingleShowTaskChange newChange(MailSingleShowTask task, String operationId, Long operatorId,
                                               String type, String requestHash, int afterRevision,
                                               LocalDate newQuotaDate, int newCount) {
        MailSingleShowTaskChange change = new MailSingleShowTaskChange();
        change.setId(IdWorker.getId());
        change.setTaskId(task.getTaskId());
        change.setOperationId(operationId);
        change.setOperatorUserId(operatorId);
        change.setOperationType(type);
        change.setRequestPayloadHash(requestHash);
        change.setBeforeVersion(task.getVersion());
        change.setAfterVersion(task.getVersion() + 1);
        change.setBeforeRevision(task.getCurrentRevision());
        change.setAfterRevision(afterRevision);
        change.setOldQuotaDate(task.getQuotaDate());
        change.setNewQuotaDate(newQuotaDate);
        change.setOldRecipientCount(task.getRecipientCount());
        change.setNewRecipientCount(newCount);
        change.setCreateTime(new Date());
        return change;
    }

    private void saveChange(MailSingleShowTaskChange change,
                            MassSingleShowTaskMutationResultVo response) {
        change.setResponseSnapshot(JSONUtil.toJsonStr(response));
        changeMapper.insert(change);
    }

    private void assertEditable(MailSingleShowTask task, SecurityUserInfo user) {
        assertTaskContext(task, user);
        if (MassSingleShowConstants.TASK_CANCELLED.equals(task.getTaskState())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_CANCELLED);
        }
        if (task.getActualActivatedAt() != null || MassSingleShowConstants.TASK_READY.equals(task.getTaskState())
                || MassSingleShowConstants.TASK_SENDING.equals(task.getTaskState())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_STARTED);
        }
        if (!MassSingleShowConstants.TASK_WAITING_START.equals(task.getTaskState())
                && !MassSingleShowConstants.TASK_BLOCKED_REVIEW.equals(task.getTaskState())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_NOT_EDITABLE);
        }
        if (!MassSingleShowConstants.MODE_SCHEDULED.equals(task.getTaskMode())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_NOT_EDITABLE);
        }
    }

    private void assertTaskContext(MailSingleShowTask task, SecurityUserInfo user) {
        assertTaskTenantOrg(task, user);
        MailAccountVo account = accountInfoService.getAccountCacheById(task.getAccountId());
        assertAccountContext(account, user);
    }

    private void assertTaskTenantOrg(MailSingleShowTask task, SecurityUserInfo user) {
        if (task == null) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        if (!Objects.equals(task.getTenantId(), user.getTenantId())
                || !Objects.equals(task.getOrgId(), user.getOrgId())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_FORBIDDEN);
        }
    }

    private void assertAccountContext(MailAccountVo account, SecurityUserInfo user) {
        if (account == null || !Objects.equals(account.getTenantId(), user.getTenantId())
                || !Objects.equals(account.getOrgId(), user.getOrgId())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_FORBIDDEN);
        }
    }

    private void assertExpectedVersion(MailSingleShowTask task, Long expectedVersion) {
        if (!Objects.equals(task.getVersion(), expectedVersion)) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
    }

    private void assertSameAcceptance(MailSingleShowTask task, String requestHash) {
        if (!Objects.equals(task.getRequestPayloadHash(), requestHash)) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_IDEMPOTENCY_CONFLICT);
        }
    }

    private void assertSameOperation(MailSingleShowTaskChange change, String requestHash) {
        if (!Objects.equals(change.getRequestPayloadHash(), requestHash)) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_OPERATION_CONFLICT);
        }
    }

    private MassSingleShowAcceptanceVo acceptanceVo(MailSingleShowTask task, boolean replayed) {
        MailSingleShowQuotaVo quota = quotaService.query(task);
        return new MassSingleShowAcceptanceVo(task.getTaskId(), task.getMailId(), task.getQuotaDate(),
                task.getRecipientCount(), quota.getRemainingCount(), task.getTaskState(), task.getVersion(), replayed);
    }

    @lombok.AllArgsConstructor
    private static class AcceptanceContext {
        private final boolean scheduled;
        private final Date plannedStartAt;
        private final LocalDate quotaDate;
        private final LinkedHashMap<String, String> recipients;
        private final String hash;
    }
}
