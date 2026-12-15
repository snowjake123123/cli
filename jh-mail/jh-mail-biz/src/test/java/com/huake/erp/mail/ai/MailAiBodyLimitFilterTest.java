package com.huake.erp.mail.ai;

import com.huake.erp.mail.ai.client.JhAiProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 邮件 AI 请求体上限：声明长度超限直接 413；没声明长度的边读边数；其他接口不受影响
 *
 * @author ai
 * @since 2026-11-20
 */
class MailAiBodyLimitFilterTest {

    private final MailAiBodyLimitFilter filter;

    MailAiBodyLimitFilterTest() {
        JhAiProperties p = new JhAiProperties();
        p.setMaxRequestBytes(10);
        filter = new MailAiBodyLimitFilter(p);
    }

    @Test
    void declaredLengthOverLimitIsRejected() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/mail/ai/polish/stream");
        req.setContent(new byte[11]);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(req, resp, chain);
        assertEquals(413, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("53005"));
        assertNull(chain.getRequest());
    }

    @Test
    void chunkedBodyOverLimitAlsoAnswersTooLong() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/mail/ai/polish/stream") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        req.setContent(new byte[11]);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        // 模拟框架：读请求体失败后写了一个通用错误
        filter.doFilter(req, resp, (request, response) -> {
            try {
                request.getInputStream().read(new byte[64], 0, 64);
            } catch (IOException exception) {
                ((MockHttpServletResponse) response).setStatus(500);
                response.getWriter().write("{\"code\":500,\"msg\":\"请求体读取失败\"}");
            }
        });
        assertEquals(413, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("53005"));
        assertTrue(!resp.getContentAsString().contains("请求体读取失败"));
    }

    @Test
    void chunkedBodyIsCountedWhileReading() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/mail/ai/estimate") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        req.setContent(new byte[11]);
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(req, new MockHttpServletResponse(), chain);
        ServletInputStream in = ((HttpServletRequest) chain.getRequest()).getInputStream();
        assertThrows(IOException.class, () -> in.read(new byte[64], 0, 64));
    }

    @Test
    void otherPathsAndSmallBodiesPass() throws Exception {
        MockHttpServletRequest other = new MockHttpServletRequest("POST", "/mail/send");
        other.setContent(new byte[100]);
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(other, new MockHttpServletResponse(), chain);
        assertNotNull(chain.getRequest());
        MockHttpServletRequest small = new MockHttpServletRequest("POST", "/mail/ai/estimate");
        small.setContent(new byte[10]);
        MockFilterChain chain2 = new MockFilterChain();
        filter.doFilter(small, new MockHttpServletResponse(), chain2);
        assertNotNull(chain2.getRequest());
    }
}
