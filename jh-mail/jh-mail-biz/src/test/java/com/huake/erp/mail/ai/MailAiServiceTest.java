package com.huake.erp.mail.ai;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.mail.ai.client.JhAiClient;
import com.huake.erp.mail.ai.client.JhAiException;
import com.huake.erp.mail.ai.client.JhAiProperties;
import com.huake.erp.mail.ai.suggest.MailAiSuggestService;
import com.huake.erp.mail.ai.vo.MailAiEstimateReqVo;
import com.huake.erp.mail.ai.vo.MailAiPreferenceVo;
import com.huake.erp.mail.ai.vo.MailAiStreamReqVo;
import com.huake.erp.mail.dao.MailAiUserPrefMapper;
import com.huake.erp.mail.entity.MailAiUserPref;
import com.huake.erp.security.model.SimpleUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 邮件 AI 编排：按钮权限不能靠配置关掉、预估不再按前端报的长度造任意大的正文、请求 ID 格式、偏好只改传了的项
 *
 * @author ai
 * @since 2026-11-20
 */
class MailAiServiceTest {

    private final JhAiClient client = mock(JhAiClient.class);
    private final MailAiUserPrefMapper prefMapper = mock(MailAiUserPrefMapper.class);
    private final MailAiSuggestService suggest = mock(MailAiSuggestService.class);
    private final MailAiService service = new MailAiService();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "jhAiClient", client);
        ReflectionTestUtils.setField(service, "jhAiProperties", new JhAiProperties());
        ReflectionTestUtils.setField(service, "userPrefMapper", prefMapper);
        ReflectionTestUtils.setField(service, "suggestService", suggest);
        SimpleUserInfo user = new SimpleUserInfo();
        user.setTenantId(1L);
        user.setUserId(2L);
        SimpleUserContextHolder.setContext(user);
        login("mail:write:ai");
        when(client.scene(any())).thenReturn(JSONObject.of("enabled", true, "maxInputChars", 60000));
        when(client.estimate(any(), any(), any())).thenReturn(JSONObject.of("balance", 100, "estimatePoints", 3));
    }

    @AfterEach
    void tearDown() {
        service.shutdown();
        SimpleUserContextHolder.clearContext();
        SecurityContextHolder.clearContext();
    }

    private static void login(String... authorities) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("u", "n/a", AuthorityUtils.createAuthorityList(authorities)));
    }

    @Test
    void withoutButtonPermissionNothingIsAvailable() {
        login("mail:write:send");
        assertTrue(service.enabledAbilities().isEmpty());
        JhAiException e = assertThrows(JhAiException.class, () -> service.estimate(estimateReq("polish", 100, null, null)));
        assertEquals("AI_NO_PERMISSION", e.getErrorName());
    }

    @Test
    void estimateRejectsTextLongerThanSceneLimitWithoutCallingJhAi() {
        JhAiException e = assertThrows(JhAiException.class,
                () -> service.estimate(estimateReq("polish", 2_000_000_000, null, null)));
        assertEquals("AI_CONTENT_TOO_LONG", e.getErrorName());
        verify(client, never()).estimate(any(), any(), any());
    }

    @Test
    void sceneLimitIsCappedByMailHardLimit() {
        when(client.scene(any())).thenReturn(JSONObject.of("enabled", true, "maxInputChars", 1_000_000));
        assertThrows(JhAiException.class, () -> service.estimate(estimateReq("translate", 200_001, null, null)));
        service.estimate(estimateReq("translate", 200_000, null, null));
        ArgumentCaptor<JSONObject> body = ArgumentCaptor.forClass(JSONObject.class);
        verify(client).estimate(eq("mail-translate"), any(), body.capture());
        assertEquals(200_000, body.getValue().getJSONObject("variables").getString("content").length());
    }

    @Test
    void suggestEstimateStaysWithinSceneLimitAndUsesRealMailCount() {
        // 100 封：两头都封顶在「场景上限 - 模板预留」，只估一次
        service.estimate(estimateReq("suggest", null, 100, null));
        ArgumentCaptor<JSONObject> body = ArgumentCaptor.forClass(JSONObject.class);
        verify(client, times(1)).estimate(eq("mail-suggest"), any(), body.capture());
        assertEquals(59000, body.getValue().getJSONObject("variables").getString("history").length());
        // 实际只有 4 封往来：按 4 封估，典型 2400、上限 12800
        service.estimate(estimateReq("suggest", null, 100, 4));
        verify(client, times(3)).estimate(eq("mail-suggest"), any(), body.capture());
        assertEquals(2400, body.getAllValues().get(2).getJSONObject("variables").getString("history").length());
        assertEquals(12800, body.getAllValues().get(3).getJSONObject("variables").getString("history").length());
    }

    @Test
    void requestIdMustBeSafeForPathAndHeader() {
        assertThrows(JhAiException.class, () -> service.cancel("../admin x"));
        MailAiStreamReqVo req = new MailAiStreamReqVo();
        req.setRequestId("bad id\r\nX: y");
        req.setText("hello");
        service.stream("polish", req);
        verify(client, never()).stream(any(), any(), any(), any());
    }

    @Test
    void streamRejectsOverlongTextBeforeCallingJhAi() {
        MailAiStreamReqVo req = new MailAiStreamReqVo();
        req.setRequestId("abcdefgh12345678");
        req.setText("x".repeat(60001));
        service.stream("polish", req);
        verify(client, never()).stream(any(), any(), any(), any());
        req.setText("x".repeat(60000));
        service.stream("polish", req);
        verify(client).stream(eq("mail-polish"), any(), any(), any());
    }

    @Test
    void savePreferenceOnlyChangesGivenFields() {
        MailAiUserPref stored = new MailAiUserPref();
        stored.setId(9L);
        stored.setPrefs("{\"visible\":true,\"targetLang\":\"de\",\"refCount\":50}");
        when(prefMapper.selectOne(any())).thenReturn(stored);
        MailAiPreferenceVo req = new MailAiPreferenceVo();
        req.setVisible(false);
        service.savePreference(req);
        ArgumentCaptor<MailAiUserPref> update = ArgumentCaptor.forClass(MailAiUserPref.class);
        verify(prefMapper).updateById(update.capture());
        MailAiPreferenceVo saved = JSON.parseObject(update.getValue().getPrefs(), MailAiPreferenceVo.class);
        assertFalse(saved.getVisible());
        assertEquals("de", saved.getTargetLang());
        assertEquals(50, saved.getRefCount());
    }

    private static MailAiEstimateReqVo estimateReq(String ability, Integer textLength, Integer refCount, Integer mailCount) {
        MailAiEstimateReqVo req = new MailAiEstimateReqVo();
        req.setAbility(ability);
        req.setTextLength(textLength);
        req.setRefCount(refCount);
        req.setMailCount(mailCount);
        return req;
    }
}
