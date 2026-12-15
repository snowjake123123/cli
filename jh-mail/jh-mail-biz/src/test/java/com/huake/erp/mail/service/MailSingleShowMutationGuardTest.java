package com.huake.erp.mail.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.mail.dao.MailAccountInfoMapper;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.dao.MailSingleShowTaskMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MailSingleShowMutationGuardTest {

    private final MailInfoMapper mailInfoMapper = mock(MailInfoMapper.class);
    private final MailSingleShowTaskMapper taskMapper = mock(MailSingleShowTaskMapper.class);
    private final MailAccountInfoMapper accountInfoMapper = mock(MailAccountInfoMapper.class);
    private MailSingleShowMutationGuard guard;

    @BeforeEach
    void setUp() {
        guard = new MailSingleShowMutationGuard();
        ReflectionTestUtils.setField(guard, "mailInfoMapper", mailInfoMapper);
        ReflectionTestUtils.setField(guard, "taskMapper", taskMapper);
        ReflectionTestUtils.setField(guard, "accountInfoMapper", accountInfoMapper);
    }

    @Test
    void locksMailBeforeTaskAndRejectsActiveTaskDeletion() {
        MailSingleShowTask task = task(MassSingleShowConstants.TASK_WAITING_START, true);
        when(taskMapper.selectByMailIdsForUpdate(anyCollection())).thenReturn(List.of(task));

        assertThrows(ServiceException.class,
                () -> guard.assertDestructiveMutationAllowed(List.of(task.getMailId())));

        InOrder order = inOrder(mailInfoMapper, taskMapper);
        order.verify(mailInfoMapper).selectMailsByIdsForUpdate(List.of(task.getMailId()));
        order.verify(taskMapper).selectByMailIdsForUpdate(List.of(task.getMailId()));
    }

    @Test
    void allowsCancelledAndFullyProjectedTerminalTasks() {
        MailSingleShowTask cancelled = task(MassSingleShowConstants.TASK_CANCELLED, true);
        MailSingleShowTask completed = task(MassSingleShowConstants.TASK_COMPLETED, false);
        when(taskMapper.selectByMailIdsForUpdate(anyCollection()))
                .thenReturn(List.of(cancelled, completed));

        assertDoesNotThrow(() -> guard.assertDestructiveMutationAllowed(
                List.of(cancelled.getMailId(), completed.getMailId())));
    }

    @Test
    void rejectsTerminalTaskUntilProjectionIsDurable() {
        MailSingleShowTask completed = task(MassSingleShowConstants.TASK_COMPLETED, true);
        when(taskMapper.selectByMailIdsForUpdate(anyCollection())).thenReturn(List.of(completed));

        assertThrows(ServiceException.class,
                () -> guard.assertDestructiveMutationAllowed(List.of(completed.getMailId())));
    }

    @Test
    void deprecatedAccountGuardUsesAccountScopedLocksAndAllowsOrdinaryMail() {
        when(mailInfoMapper.selectDeprecatedMailIdsForUpdate(9L)).thenReturn(List.of(10L, 11L));
        when(taskMapper.selectByDeprecatedAccountForUpdate(9L)).thenReturn(List.of());

        assertEquals(true, guard.lockDeprecatedAccountAndAssertAllowed(9L));

        InOrder order = inOrder(mailInfoMapper, taskMapper);
        order.verify(mailInfoMapper).selectDeprecatedMailIdsForUpdate(9L);
        order.verify(taskMapper).selectByDeprecatedAccountForUpdate(9L);
        verify(mailInfoMapper, never()).selectMailsByIdsForUpdate(anyCollection());
    }

    @Test
    void deprecatedAccountGuardSkipsTaskQueryWhenNothingToClear() {
        when(mailInfoMapper.selectDeprecatedMailIdsForUpdate(9L)).thenReturn(List.of());

        assertEquals(false, guard.lockDeprecatedAccountAndAssertAllowed(9L));

        verify(taskMapper, never()).selectByDeprecatedAccountForUpdate(9L);
    }

    @Test
    void deprecatedAccountGuardRejectsActiveMassTask() {
        MailSingleShowTask task = task(MassSingleShowConstants.TASK_READY, true);
        when(mailInfoMapper.selectDeprecatedMailIdsForUpdate(9L)).thenReturn(List.of(task.getMailId()));
        when(taskMapper.selectByDeprecatedAccountForUpdate(9L)).thenReturn(List.of(task));

        assertThrows(ServiceException.class,
                () -> guard.lockDeprecatedAccountAndAssertAllowed(9L));
    }

    @Test
    void historicalAccountCleanupRejectsActiveTask() {
        MailAccountInfo deletedAccount = account(3L, NormalDeleteEnum.DELETED.getKey());
        when(accountInfoMapper.selectByIdForUpdateIgnoreTenant(3L)).thenReturn(deletedAccount);
        when(taskMapper.selectNonTerminalTaskIdsByAccountIdForUpdate(
                deletedAccount.getTenantId(), deletedAccount.getOrgId(), 3L)).thenReturn(List.of(10L));

        assertThrows(ServiceException.class,
                () -> guard.lockDeletedAccountsForCleanup(List.of(3L)));
    }

    @Test
    void historicalAccountCleanupLocksInOrderAndSkipsActiveAccount() {
        MailAccountInfo activeAccount = account(2L, NormalDeleteEnum.NORMAL.getKey());
        MailAccountInfo deletedAccount = account(3L, NormalDeleteEnum.DELETED.getKey());
        when(accountInfoMapper.selectByIdForUpdateIgnoreTenant(2L)).thenReturn(activeAccount);
        when(accountInfoMapper.selectByIdForUpdateIgnoreTenant(3L)).thenReturn(deletedAccount);

        assertEquals(List.of(3L), guard.lockDeletedAccountsForCleanup(List.of(3L, 2L, 3L)));

        InOrder order = inOrder(accountInfoMapper);
        order.verify(accountInfoMapper).selectByIdForUpdateIgnoreTenant(2L);
        order.verify(accountInfoMapper).selectByIdForUpdateIgnoreTenant(3L);
    }

    private MailAccountInfo account(Long accountId, Integer deleteFlag) {
        MailAccountInfo account = new MailAccountInfo();
        account.setAccountId(accountId);
        account.setTenantId(100L);
        account.setOrgId(200L);
        account.setDeleteFlag(deleteFlag);
        return account;
    }

    private MailSingleShowTask task(String state, boolean projectionPending) {
        MailSingleShowTask task = new MailSingleShowTask();
        task.setTaskId(1L);
        task.setMailId(2L);
        task.setTaskState(state);
        task.setProjectionPending(projectionPending);
        return task;
    }
}
