package com.huake.erp.user.internal.ai;

import com.huake.erp.common.tools.util.AiSignUtil;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.List;
import javax.servlet.ServletInputStream;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 主服务 /internal/ai/** 验签测试
 *
 * @author ai
 * @since 2026-11-15
 */
class AiInternalSignFilterTest {

    private static final String SECRET = "unit-test-secret";
    private static final String BODY = "{\"pageNum\":1}";
    /** 过期和超出 long 范围的时间戳 */
    private static final List<String> INVALID_TIMESTAMPS = List.of("100", "9999999999999999999999");
    private final Set<String> seen = ConcurrentHashMap.newKeySet();

    private AiInternalSignFilter filter() {
        AiInternalSignProperties p = new AiInternalSignProperties();
        p.setSecret(SECRET);
        return new AiInternalSignFilter(p, (k, t) -> {
            assertEquals(660L, t.longValue());
            return seen.add(k);
        });
    }

    private MockHttpServletRequest req(String contextPath, String signPath, String nonce) {
        long ts = System.currentTimeMillis();
        MockHttpServletRequest r = new MockHttpServletRequest("POST", contextPath + "/internal/ai/tenants/page");
        r.setContextPath(contextPath);
        r.setContent(BODY.getBytes(StandardCharsets.UTF_8));
        r.addHeader(AiSignUtil.HEADER_APP, "jh-ai");
        r.addHeader(AiSignUtil.HEADER_TIMESTAMP, String.valueOf(ts));
        r.addHeader(AiSignUtil.HEADER_NONCE, nonce);
        r.addHeader(AiSignUtil.HEADER_SIGN, AiSignUtil.sign(SECRET, String.valueOf(ts), nonce, "POST",
                signPath, BODY.getBytes(StandardCharsets.UTF_8)));
        return r;
    }

    @Test
    void noContextPath() throws Exception {
        MockHttpServletResponse resp = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter().doFilter(req("", "/internal/ai/tenants/page", "a"), resp, chain);
        assertEquals(200, resp.getStatus());
        assertEquals(BODY, new String(chain.getRequest().getInputStream().readAllBytes(), StandardCharsets.UTF_8));
    }

    @Test
    void contextPathSignedEitherWay() throws Exception {
        MockHttpServletResponse full = new MockHttpServletResponse();
        filter().doFilter(req("/api", "/api/internal/ai/tenants/page", "b"), full, new MockFilterChain());
        assertEquals(200, full.getStatus());
        MockHttpServletResponse logical = new MockHttpServletResponse();
        filter().doFilter(req("/api", "/internal/ai/tenants/page", "c"), logical, new MockFilterChain());
        assertEquals(200, logical.getStatus());
    }

    @Test
    void wrongPathOrReplayRejected() throws Exception {
        MockHttpServletResponse wrong = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter().doFilter(req("", "/internal/ai/other", "d"), wrong, chain);
        assertEquals(401, wrong.getStatus());
        assertNull(chain.getRequest());
        AiInternalSignFilter f = filter();
        MockHttpServletResponse first = new MockHttpServletResponse();
        f.doFilter(req("", "/internal/ai/tenants/page", "e"), first, new MockFilterChain());
        MockHttpServletResponse second = new MockHttpServletResponse();
        f.doFilter(req("", "/internal/ai/tenants/page", "e"), second, new MockFilterChain());
        assertEquals(200, first.getStatus());
        assertEquals(401, second.getStatus());
    }

    @Test
    void rejectsInvalidHeadersBeforeOpeningBody() throws Exception {
        MockHttpServletRequest r = new MockHttpServletRequest() {
            @Override
            public ServletInputStream getInputStream() {
                throw new AssertionError("body read before authentication");
            }
        };
        r.addHeader(AiSignUtil.HEADER_APP, "jh-ai");
        r.addHeader(AiSignUtil.HEADER_NONCE, "n");
        r.addHeader(AiSignUtil.HEADER_SIGN, "signature");
        for (String timestamp : INVALID_TIMESTAMPS) {
            r.removeHeader(AiSignUtil.HEADER_TIMESTAMP);
            r.addHeader(AiSignUtil.HEADER_TIMESTAMP, timestamp);
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter().doFilter(r, response, new MockFilterChain());
            assertEquals(401, response.getStatus());
        }
    }

    @Test
    void rejectsOversizedKnownAndStreamingBodies() throws Exception {
        MockHttpServletRequest known = req("", "/internal/ai/tenants/page", "large");
        known.setContent(new byte[1024 * 1024 + 1]);
        MockHttpServletRequest unknown = new MockHttpServletRequest() {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        unknown.setContent(known.getContentAsByteArray());
        known.getHeaderNames().asIterator().forEachRemaining(name -> unknown.addHeader(name, known.getHeader(name)));
        for (MockHttpServletRequest r : List.of(known, unknown)) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();
            filter().doFilter(r, response, chain);
            assertEquals(413, response.getStatus());
            assertNull(chain.getRequest());
        }
    }

    @Test
    void sharedVector() {
        assertEquals("f9ed62c3488b099ecd6bbbebe323976ed6f25d76d7fbe4c056f92cb8c304810f",
                AiSignUtil.sign("k", "1700000000000", "n", "POST", "/internal/x", new byte[0]));
    }
}
