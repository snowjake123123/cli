package com.huake.erp.mail.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.dao.MailAccountInfoMapper;
import com.huake.erp.mail.dao.MailSingleShowTaskMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MailAccountInfoServiceRiskGuardTest {

    private final MailAccountInfoMapper accountInfoMapper = mock(MailAccountInfoMapper.class);
    private final MailSingleShowTaskMapper taskMapper = mock(MailSingleShowTaskMapper.class);
    private MailAccountInfoService service;

    @BeforeEach
    void setUp() {
        service = new MailAccountInfoService();
        ReflectionTestUtils.setField(service, "mailAccountInfoMapper", accountInfoMapper);
        ReflectionTestUtils.setField(service, "mailSingleShowTaskMapper", taskMapper);
    }

    @Test
    void rejectsAnyAccountOutsideCurrentTenantAndOrgBeforeMutation() {
        SecurityUserInfo user = user();
        when(accountInfoMapper.selectActiveByIdForUpdate(1L, user.getTenantId(), user.getOrgId()))
                .thenReturn(account(1L, user));
        when(taskMapper.selectNonTerminalTaskIdsByAccountIdForUpdate(
                user.getTenantId(), user.getOrgId(), 1L))
                .thenReturn(Collections.emptyList());
        when(accountInfoMapper.selectActiveByIdForUpdate(2L, user.getTenantId(), user.getOrgId()))
                .thenReturn(null);

        assertThrows(ServiceException.class,
                () -> service.lockOwnedActiveAccountIds(List.of(2L, 1L), user, true));

        InOrder order = inOrder(accountInfoMapper);
        order.verify(accountInfoMapper).selectActiveByIdForUpdate(1L, user.getTenantId(), user.getOrgId());
        order.verify(accountInfoMapper).selectActiveByIdForUpdate(2L, user.getTenantId(), user.getOrgId());
    }

    @Test
    void usesCurrentTaskReadAndRejectsBusyAccount() {
        SecurityUserInfo user = user();
        when(accountInfoMapper.selectActiveByIdForUpdate(1L, user.getTenantId(), user.getOrgId()))
                .thenReturn(account(1L, user));
        when(taskMapper.selectNonTerminalTaskIdsByAccountIdForUpdate(
                user.getTenantId(), user.getOrgId(), 1L)).thenReturn(List.of(10L));

        assertThrows(ServiceException.class,
                () -> service.lockOwnedActiveAccountIds(List.of(1L), user, true));

        verify(taskMapper).selectNonTerminalTaskIdsByAccountIdForUpdate(
                user.getTenantId(), user.getOrgId(), 1L);
    }

    private MailAccountInfo account(Long accountId, SecurityUserInfo user) {
        MailAccountInfo account = new MailAccountInfo();
        account.setAccountId(accountId);
        account.setTenantId(user.getTenantId());
        account.setOrgId(user.getOrgId());
        return account;
    }

    private SecurityUserInfo user() {
        SecurityUserInfo user = new SecurityUserInfo();
        user.setTenantId(100L);
        user.setOrgId(200L);
        return user;
    }
}
