package com.huake.erp.user.service;

import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.event.AccountPasswordChangedEvent;
import com.huake.erp.user.vo.req.SysTenantResetPwdVo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 管理员重置员工密码（离职账号改密码交给新人）后发布密码修改事件，由令牌服务销毁原有 AI Agent 令牌
 *
 * @author kian
 * @since 2026-11-13
 */
class SysUserServiceResetPwdTest {

    @Test
    void resetPublishesPasswordChangedForAccounts() {
        SysUserMapper mapper = mock(SysUserMapper.class);
        when(mapper.resetUserPwd(any(), anyString())).thenReturn(2);
        when(mapper.listAccountIdsByUserIds(any())).thenReturn(List.of(100L, 200L));
        HuakePasswordEncoder encoder = mock(HuakePasswordEncoder.class);
        when(encoder.encode(any())).thenReturn("encoded");
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        SysUserService service = new SysUserService();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        ReflectionTestUtils.setField(service, "passwordEncoder", encoder);
        ReflectionTestUtils.setField(service, "applicationEventPublisher", publisher);

        SysTenantResetPwdVo vo = new SysTenantResetPwdVo();
        vo.setPassword("NewPass#1");
        vo.setUserIds(Set.of(1L, 2L));
        service.resetUserPwd(vo);

        ArgumentCaptor<AccountPasswordChangedEvent> event = ArgumentCaptor.forClass(AccountPasswordChangedEvent.class);
        verify(publisher).publishEvent(event.capture());
        assertEquals(List.of(100L, 200L), event.getValue().getAccountIds());
    }
}
