package com.huake.erp.security.agent;

import com.huake.erp.common.config.agent.AgentConfirmTokenService;
import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.common.config.agent.AgentWriteExecutor;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentPreviewData;
import com.huake.erp.model.base.vo.agent.AgentPreviewRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 写入预览第一项固定为本次写入的组织
 *
 * @author kian
 * @since 2026-11-10
 */
class AgentWritePreviewOrgTest {

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    @Test
    void previewStartsWithTargetOrg() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest("POST", "/agent/customer/create")));
        SecurityUserInfo user = new SecurityUserInfo();
        user.setUserId(10L);
        user.setOrgId(22L);
        user.setOrgName("西安盖文生物科技有限公司");
        SecurityUtil.setUser(user);
        AgentConfirmTokenService tokens = mock(AgentConfirmTokenService.class);
        when(tokens.issue(any())).thenReturn("ct_x");
        AgentWriteExecutor executor = new AgentWriteExecutor(tokens, mock(AgentRateLimiter.class));

        AgentPreviewData data = new AgentPreviewData().put("客户名称", "ACME").put(AgentCons.PREVIEW_ORG_LABEL, "伪造");
        BaseResult<?> result = executor.execute("customer.create", new Object(), () -> BaseResult.ofSuccess(data), () -> null);

        AgentPreviewRespVo preview = (AgentPreviewRespVo) result.getData();
        List<String> keys = List.copyOf(preview.getWillWrite().keySet());
        assertEquals(List.of(AgentCons.PREVIEW_ORG_LABEL, "客户名称"), keys);
        assertEquals("西安盖文生物科技有限公司", preview.getWillWrite().get(AgentCons.PREVIEW_ORG_LABEL));
    }
}
