package com.huake.erp.mail.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.dao.MailSingleShowDetailMapper;
import com.huake.erp.mail.dao.MailSingleShowTaskMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailSingleShowDailyQuota;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.util.MassSingleShowHashUtil;
import com.huake.erp.mail.util.MassSingleShowTimeUtil;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSingleShowQuotaVo;
import com.huake.erp.mail.vo.send.MassSingleShowAcceptanceVo;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Date;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MailSingleShowTaskServiceTest {

    private final MailSingleShowTaskMapper taskMapper = mock(MailSingleShowTaskMapper.class);
    private final MailInfoMapper mailInfoMapper = mock(MailInfoMapper.class);
    private final MailSingleShowDetailMapper detailMapper = mock(MailSingleShowDetailMapper.class);
    private final MailSingleShowQuotaService quotaService = mock(MailSingleShowQuotaService.class);
    private final MailSingleShowIntervalService intervalService = mock(MailSingleShowIntervalService.class);
    private final MailAccountInfoService accountInfoService = mock(MailAccountInfoService.class);
    private final MailSingleShowDetailService detailService = mock(MailSingleShowDetailService.class);
    private final MailSenderFingerprintService fingerprintService = mock(MailSenderFingerprintService.class);
    private MailSingleShowTaskService service;

    @BeforeEach
    void setUp() {
        service = new MailSingleShowTaskService();
        ReflectionTestUtils.setField(service, "taskMapper", taskMapper);
        ReflectionTestUtils.setField(service, "mailInfoMapper", mailInfoMapper);
        ReflectionTestUtils.setField(service, "detailMapper", detailMapper);
        ReflectionTestUtils.setField(service, "quotaService", quotaService);
        ReflectionTestUtils.setField(service, "intervalService", intervalService);
        ReflectionTestUtils.setField(service, "accountInfoService", accountInfoService);
        ReflectionTestUtils.setField(service, "detailService", detailService);
        ReflectionTestUtils.setField(service, "fingerprintService", fingerprintService);
        ReflectionTestUtils.setField(service, "acceptEnabled", true);
    }

    @Test
    void overdueReservationIsReleasedAndBlockedInsteadOfConsumingToday() {
        MailSingleShowTask task = waitingTask();
        task.setQuotaDate(MassSingleShowTimeUtil.today().minusDays(1));
        when(taskMapper.selectByIdForUpdate(task.getTaskId())).thenReturn(task);
        when(taskMapper.blockExpiredReservation(eq(task.getTaskId()), eq(task.getVersion()), anyString()))
                .thenReturn(1);

        assertFalse(service.activate(task.getTaskId(), task.getVersion()));

        verify(quotaService).releaseReservation(task);
        verify(quotaService, never()).activate(task);
        verify(taskMapper, never()).activate(eq(task.getTaskId()), eq(task.getVersion()),
                anyInt(), anyInt(), anyString());
    }

    @Test
    void sameDayReservationActivatesExactlyOnce() {
        MailSingleShowTask task = waitingTask();
        task.setQuotaDate(MassSingleShowTimeUtil.today());
        task.setSenderFingerprint("sender-key");
        when(taskMapper.selectByIdForUpdate(task.getTaskId())).thenReturn(task);
        when(intervalService.load(task.getTenantId(), task.getOrgId()))
                .thenReturn(new MailSingleShowIntervalService.IntervalSnapshot(30, 360));
        when(taskMapper.activate(task.getTaskId(), task.getVersion(), 30, 360, "sender-key"))
                .thenReturn(1);

        assertTrue(service.activate(task.getTaskId(), task.getVersion()));

        verify(quotaService).activate(task);
        verify(detailMapper).makeFirstDue(task.getTaskId(), task.getCurrentRevision());
        verify(quotaService, never()).releaseReservation(task);
    }

    @Test
    void existingDraftMustStillExistAfterRowLockBeforeQuotaIsTouched() {
        MailAccountVo account = account();
        SecurityUserInfo user = user();
        MailAccountInfo activeAccount = new MailAccountInfo();
        activeAccount.setAccountId(account.getAccountId());
        activeAccount.setAccountNo(account.getAccountNo());
        activeAccount.setTenantId(account.getTenantId());
        activeAccount.setOrgId(account.getOrgId());
        activeAccount.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
        activeAccount.setServerSyncSwitch(true);
        when(accountInfoService.lockActiveAccount(account.getAccountId(), user.getTenantId(), user.getOrgId()))
                .thenReturn(activeAccount);
        when(accountInfoService.getAccountById(account.getAccountId())).thenReturn(account);
        when(mailInfoMapper.selectMailByIdForUpdate(99L)).thenReturn(null);

        MailSendContentVo content = new MailSendContentVo();
        content.setRequestId("request-1");
        content.setTos(Set.of("to@example.com"));

        assertThrows(ServiceException.class,
                () -> service.accept(99L, content, account, user, true));

        verify(taskMapper, never()).insertIgnore(org.mockito.ArgumentMatchers.any());
        verify(quotaService, never()).consume(org.mockito.ArgumentMatchers.any(), anyInt());
        verify(quotaService, never()).reserve(org.mockito.ArgumentMatchers.any(), anyInt());
    }

    @Test
    void disabledAccountIsRejectedBeforeQuotaIsTouched() {
        assertUnavailableAccountRejected(EnableDisableEnum.DISABLE.getValue(), true);
    }

    @Test
    void accountWithoutServerSyncIsRejectedBeforeQuotaIsTouched() {
        assertUnavailableAccountRejected(EnableDisableEnum.ENABLE.getValue(), false);
    }

    @Test
    void scheduledAcceptanceCanBeReplayedAfterItsPlannedTime() {
        MailAccountVo account = account();
        SecurityUserInfo user = user();
        MailSendContentVo content = new MailSendContentVo();
        content.setRequestId("request-scheduled-replay");
        content.setTos(Set.of("to@example.com"));
        content.setIsTimed(true);
        content.setSendTime(new Date(System.currentTimeMillis() - 60_000L));

        MailSingleShowTask task = new MailSingleShowTask();
        task.setTaskId(101L);
        task.setMailId(99L);
        task.setQuotaDate(LocalDate.now().minusDays(1));
        task.setRecipientCount(1);
        task.setTaskState(MassSingleShowConstants.TASK_WAITING_START);
        task.setVersion(0L);
        task.setRequestPayloadHash(MassSingleShowHashUtil.acceptanceHash(account.getAccountId(),
                MassSingleShowConstants.MODE_SCHEDULED, content.getSendTime(), content));
        MailAccountInfo activeAccount = new MailAccountInfo();
        activeAccount.setAccountId(account.getAccountId());
        activeAccount.setTenantId(account.getTenantId());
        activeAccount.setOrgId(account.getOrgId());
        when(accountInfoService.lockActiveAccount(account.getAccountId(), user.getTenantId(), user.getOrgId()))
                .thenReturn(activeAccount);
        when(accountInfoService.getAccountById(account.getAccountId())).thenReturn(account);
        MailInfo sentMail = new MailInfo();
        sentMail.setMailId(99L);
        sentMail.setAccountId(account.getAccountId());
        sentMail.setTenantId(account.getTenantId());
        sentMail.setOrgId(account.getOrgId());
        sentMail.setSendStatus(MailSendStatusEnum.SUCCESS.getKey());
        when(mailInfoMapper.selectMailByIdForUpdate(99L)).thenReturn(sentMail);
        when(taskMapper.selectByRequestIdForUpdate(user.getTenantId(), user.getOrgId(),
                account.getAccountId(), content.getRequestId())).thenReturn(task);
        MailSingleShowQuotaVo quota = new MailSingleShowQuotaVo();
        quota.setRemainingCount(99);
        when(quotaService.query(task)).thenReturn(quota);

        MassSingleShowAcceptanceVo replay = service.accept(99L, content, account, user, true);

        assertTrue(replay.isReplayed());
    }

    @Test
    void acceptanceHashHasUnambiguousFieldBoundaries() {
        MailSendContentVo first = new MailSendContentVo();
        first.setTos(Set.of("to@example.com"));
        first.setTitle("a|b");
        first.setContent("c");
        MailSendContentVo second = new MailSendContentVo();
        second.setTos(Set.of("to@example.com"));
        second.setTitle("a");
        second.setContent("b|c");

        assertNotEquals(MassSingleShowHashUtil.acceptanceHash(3L,
                        MassSingleShowConstants.MODE_IMMEDIATE, null, first),
                MassSingleShowHashUtil.acceptanceHash(3L,
                        MassSingleShowConstants.MODE_IMMEDIATE, null, second));
    }

    @Test
    void cancelledTaskCanBeRearmedOnTheSameDraftWithoutInsertingAnotherTask() {
        MailAccountVo account = account();
        SecurityUserInfo user = user();
        MailAccountInfo activeAccount = new MailAccountInfo();
        activeAccount.setAccountId(account.getAccountId());
        activeAccount.setAccountNo(account.getAccountNo());
        activeAccount.setTenantId(account.getTenantId());
        activeAccount.setOrgId(account.getOrgId());
        activeAccount.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
        activeAccount.setServerSyncSwitch(true);
        when(accountInfoService.lockActiveAccount(account.getAccountId(), user.getTenantId(), user.getOrgId()))
                .thenReturn(activeAccount);

        MailInfo draft = new MailInfo();
        draft.setMailId(99L);
        draft.setAccountId(account.getAccountId());
        draft.setTenantId(account.getTenantId());
        draft.setOrgId(account.getOrgId());
        draft.setSendStatus(MailSendStatusEnum.UN_SEND.getKey());
        when(mailInfoMapper.selectMailByIdForUpdate(99L)).thenReturn(draft);

        MailSingleShowTask cancelled = waitingTask();
        cancelled.setMailId(99L);
        cancelled.setTaskState(MassSingleShowConstants.TASK_CANCELLED);
        cancelled.setVersion(5L);
        when(taskMapper.selectByMailIdForUpdate(99L)).thenReturn(cancelled);
        when(taskMapper.rearmCancelled(any(MailSingleShowTask.class), eq(5L))).thenReturn(1);
        when(intervalService.load(user.getTenantId(), user.getOrgId()))
                .thenReturn(new MailSingleShowIntervalService.IntervalSnapshot(30, 360));
        when(fingerprintService.quotaSubjectKey(activeAccount)).thenReturn("quota-key");
        MailSingleShowDailyQuota quota = new MailSingleShowDailyQuota();
        quota.setDailyLimit(100);
        quota.setReservedCount(0);
        quota.setConsumedCount(1);
        when(quotaService.consume(any(MailSingleShowTask.class), eq(1))).thenReturn(quota);

        MailSendContentVo content = new MailSendContentVo();
        content.setRequestId("request-after-cancel");
        content.setTos(Set.of("to@example.com"));

        MassSingleShowAcceptanceVo result = service.accept(99L, content, account, user, true);

        assertFalse(result.isReplayed());
        assertEquals(cancelled.getTaskId(), result.getTaskId());
        assertEquals(6L, result.getTaskVersion());
        assertEquals(2, cancelled.getCurrentRevision());
        assertEquals(MassSingleShowConstants.TASK_READY, cancelled.getTaskState());
        verify(taskMapper, never()).insertIgnore(any(MailSingleShowTask.class));
        verify(detailService).saveBatch(org.mockito.ArgumentMatchers.anyList());
    }

    @Test
    void scheduledEditAtomicallyReplacesTaskWithoutCancellingItFirst() {
        MailAccountVo account = account();
        SecurityUserInfo user = user();
        MailAccountInfo activeAccount = new MailAccountInfo();
        activeAccount.setAccountId(account.getAccountId());
        activeAccount.setAccountNo(account.getAccountNo());
        activeAccount.setTenantId(account.getTenantId());
        activeAccount.setOrgId(account.getOrgId());
        activeAccount.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
        activeAccount.setServerSyncSwitch(true);
        when(accountInfoService.lockActiveAccount(account.getAccountId(), user.getTenantId(), user.getOrgId()))
                .thenReturn(activeAccount);
        when(accountInfoService.getAccountCacheById(account.getAccountId())).thenReturn(account);
        when(fingerprintService.quotaSubjectKey(activeAccount)).thenReturn("quota-key");

        MailInfo draft = new MailInfo();
        draft.setMailId(99L);
        draft.setAccountId(account.getAccountId());
        draft.setTenantId(account.getTenantId());
        draft.setOrgId(account.getOrgId());
        draft.setSendStatus(MailSendStatusEnum.UN_SEND.getKey());
        when(mailInfoMapper.selectMailByIdForUpdate(99L)).thenReturn(draft);

        MailSingleShowTask task = waitingTask();
        task.setMailId(99L);
        task.setQuotaDate(MassSingleShowTimeUtil.today().plusDays(1));
        task.setRecipientCount(1);
        when(taskMapper.selectByMailIdForUpdate(99L)).thenReturn(task);
        when(taskMapper.replaceBeforeStart(any(MailSingleShowTask.class), eq(4L))).thenReturn(1);
        MailSingleShowQuotaVo oldQuota = new MailSingleShowQuotaVo();
        oldQuota.setRemainingCount(99);
        MailSingleShowQuotaVo newQuota = new MailSingleShowQuotaVo();
        newQuota.setRemainingCount(98);
        when(quotaService.moveReservation(eq(task), eq(true), any(LocalDate.class), eq(2)))
                .thenReturn(new MailSingleShowQuotaService.QuotaMutationResult(oldQuota, newQuota));

        MailSendContentVo content = new MailSendContentVo();
        content.setRequestId("request-edit-scheduled");
        content.setMassSingleShowTaskId(task.getTaskId());
        content.setMassSingleShowTaskVersion(task.getVersion());
        content.setTos(Set.of("one@example.com", "two@example.com"));
        content.setIsTimed(true);
        content.setSendTime(new Date(System.currentTimeMillis() + 86_400_000L));

        MassSingleShowAcceptanceVo result = service.accept(99L, content, account, user, true);

        assertEquals(task.getTaskId(), result.getTaskId());
        assertEquals(5L, result.getTaskVersion());
        assertEquals(98, result.getRemainingCount());
        assertEquals(2, task.getCurrentRevision());
        assertEquals(2, task.getRecipientCount());
        assertEquals(MassSingleShowConstants.TASK_WAITING_START, task.getTaskState());
        verify(detailMapper).replaceRevision(task.getTaskId(), 1, MassSingleShowConstants.DETAIL_REPLACED);
        verify(taskMapper, never()).cancelBeforeStart(any(), any(), any(), any());
        verify(quotaService, never()).activate(task);
        verify(detailService).saveBatch(org.mockito.ArgumentMatchers.anyList());
    }

    private void assertUnavailableAccountRejected(Integer accountStatus, Boolean serverSyncSwitch) {
        MailAccountVo account = account();
        SecurityUserInfo user = user();
        MailAccountInfo activeAccount = new MailAccountInfo();
        activeAccount.setAccountId(account.getAccountId());
        activeAccount.setTenantId(account.getTenantId());
        activeAccount.setOrgId(account.getOrgId());
        activeAccount.setAccountStatus(accountStatus);
        activeAccount.setServerSyncSwitch(serverSyncSwitch);
        when(accountInfoService.lockActiveAccount(account.getAccountId(), user.getTenantId(), user.getOrgId()))
                .thenReturn(activeAccount);

        MailSendContentVo content = new MailSendContentVo();
        content.setRequestId("request-unavailable");
        content.setTos(Set.of("to@example.com"));

        assertThrows(ServiceException.class,
                () -> service.accept(99L, content, account, user, false));

        verify(taskMapper, never()).insertIgnore(org.mockito.ArgumentMatchers.any());
        verify(quotaService, never()).consume(org.mockito.ArgumentMatchers.any(), anyInt());
        verify(quotaService, never()).reserve(org.mockito.ArgumentMatchers.any(), anyInt());
    }

    private MailSingleShowTask waitingTask() {
        MailSingleShowTask task = new MailSingleShowTask();
        task.setTaskId(100L);
        task.setTenantId(1L);
        task.setOrgId(2L);
        task.setAccountId(3L);
        task.setQuotaSubjectKey("quota-key");
        task.setRecipientCount(60);
        task.setVersion(4L);
        task.setCurrentRevision(1);
        task.setTaskMode(MassSingleShowConstants.MODE_SCHEDULED);
        task.setTaskState(MassSingleShowConstants.TASK_WAITING_START);
        task.setQuotaState(MassSingleShowConstants.QUOTA_RESERVED);
        task.setPlannedStartAt(new Date(System.currentTimeMillis() - 1000L));
        return task;
    }

    private MailAccountVo account() {
        MailAccountVo account = new MailAccountVo();
        account.setAccountId(3L);
        account.setAccountNo("sender@example.com");
        account.setTenantId(1L);
        account.setOrgId(2L);
        return account;
    }

    private SecurityUserInfo user() {
        SecurityUserInfo user = new SecurityUserInfo();
        user.setUserId(4L);
        user.setTenantId(1L);
        user.setOrgId(2L);
        return user;
    }
}
