package com.huake.erp.mail.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.huake.erp.mail.ai.vo.MailAiEstimateRespVo;
import com.huake.erp.mail.ai.vo.MailAiStreamReqVo;
import com.huake.erp.mail.controller.MailAiController;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 邮件 AI 积分数字序列化与 SSE 代理防缓冲响应头测试
 *
 * @author ai
 * @since 2026-11-20
 */
class MailAiEstimateRespVoTest {

    @Test
    void serializesPointsAsNumbersEvenWithGlobalLongToStringSerializer() throws Exception {
        ObjectMapper om = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, ToStringSerializer.instance);
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);
        om.registerModule(module);

        MailAiEstimateRespVo vo = new MailAiEstimateRespVo(123456L, 10L, 50L);
        String json = om.writeValueAsString(vo);
        assertTrue(json.contains("\"balance\":123456"), "balance should be JSON number: " + json);
        assertTrue(json.contains("\"min\":10"), "min should be JSON number: " + json);
        assertTrue(json.contains("\"max\":50"), "max should be JSON number: " + json);
    }

    @Test
    void streamSetsXAccelBufferingNoHeader() {
        MailAiService service = mock(MailAiService.class);
        MailAiStreamReqVo req = new MailAiStreamReqVo();
        SseEmitter expected = new SseEmitter();
        when(service.stream("polish", req)).thenReturn(expected);

        MailAiController controller = new MailAiController();
        ReflectionTestUtils.setField(controller, "mailAiService", service);
        MockHttpServletResponse response = new MockHttpServletResponse();

        SseEmitter actual = controller.stream("polish", req, response);
        assertSame(expected, actual);
        assertEquals("no", response.getHeader("X-Accel-Buffering"));
    }
}
