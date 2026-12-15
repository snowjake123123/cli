package com.huake.erp.user.internal.ai;

import com.huake.erp.common.tools.util.AiSignUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpMethod;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ReadListener;
import javax.servlet.ServletException;
import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.BiPredicate;

/**
 * /internal/ai/** 验签：只放行 jh-ai 的合法签名请求。
 * <p>
 * 这些接口用 {@code @IgnoreAuth} 跳过用户令牌（jh-ai 没有用户令牌），本过滤器是唯一门禁。
 * 网关把 /api/** 转给主服务，所以不能只靠「不经网关」。
 * path 既接受实际请求路径，也接受去掉 context-path 后的路径（主服务各环境 context-path 不一致）。
 *
 * @author ai
 * @since 2026-11-15
 */
@Slf4j
public class AiInternalSignFilter extends OncePerRequestFilter {

    private static final int MAX_BODY_BYTES = 1024 * 1024;
    private static final int MAX_NONCE_LENGTH = 64;
    private static final String NONCE_KEY_PREFIX = "ai:internal:nonce:";
    /**
     * 时间戳最多 18 位，保证解析成 long 不溢出
     */
    private static final int MAX_TIMESTAMP_DIGITS = 18;

    private final AiInternalSignProperties properties;
    private final BiPredicate<String, Long> nonceFirstSeen;

    /**
     * 构造
     *
     * @param properties     签名配置
     * @param nonceFirstSeen nonce 首次出现返回 true（键, 保留秒数）
     */
    public AiInternalSignFilter(AiInternalSignProperties properties, BiPredicate<String, Long> nonceFirstSeen) {
        this.properties = properties;
        this.nonceFirstSeen = nonceFirstSeen;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String reason = verifyHeaders(request);
        byte[] body = null;
        if (reason == null) {
            if (request.getContentLengthLong() > MAX_BODY_BYTES) {
                response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
                return;
            }
            body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
            if (body.length > MAX_BODY_BYTES) {
                response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
                return;
            }
            reason = verifySignature(request, body);
        }
        if (reason != null) {
            log.warn("内部接口验签失败 uri={} app={} reason={}", request.getRequestURI(),
                    request.getHeader(AiSignUtil.HEADER_APP), reason);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"success\":false,\"msg\":\"unauthorized\",\"data\":null}");
            return;
        }
        chain.doFilter(new CachedBodyRequest(request, body), response);
    }

    private String verifyHeaders(HttpServletRequest request) {
        String secret = properties.getSecret();
        String app = request.getHeader(AiSignUtil.HEADER_APP);
        String timestamp = request.getHeader(AiSignUtil.HEADER_TIMESTAMP);
        String nonce = request.getHeader(AiSignUtil.HEADER_NONCE);
        String reason = null;
        if (StringUtils.isBlank(secret)) {
            reason = "未配置 ai.internal.secret";
        } else if (StringUtils.isBlank(app) || StringUtils.isBlank(request.getHeader(AiSignUtil.HEADER_SIGN))) {
            reason = "缺少签名头";
        } else if (!StringUtils.equals(properties.getAllowedApp(), app)) {
            reason = "调用方不允许";
        } else if (!isFresh(timestamp)) {
            reason = "时间戳无效或超出允许误差";
        } else if (StringUtils.isBlank(nonce) || nonce.length() > MAX_NONCE_LENGTH) {
            reason = "nonce 无效";
        }
        return reason;
    }

    private String verifySignature(HttpServletRequest request, byte[] body) {
        String nonce = request.getHeader(AiSignUtil.HEADER_NONCE);
        if (!signMatches(request, properties.getSecret(), request.getHeader(AiSignUtil.HEADER_TIMESTAMP), nonce, body)) {
            return "签名不匹配";
        }
        String key = NONCE_KEY_PREFIX + request.getHeader(AiSignUtil.HEADER_APP) + ":" + nonce;
        return nonceFirstSeen.test(key, properties.getMaxSkewSeconds() * 2L + 60L) ? null : "nonce 重复";
    }

    private static boolean signMatches(HttpServletRequest request, String secret, String timestamp, String nonce,
                                       byte[] body) {
        String sign = request.getHeader(AiSignUtil.HEADER_SIGN);
        byte[] payload = payload(request, body);
        String uri = request.getRequestURI();
        if (AiSignUtil.verify(secret, timestamp, nonce, request.getMethod(), uri, payload, sign)) {
            return true;
        }
        String contextPath = StringUtils.removeEnd(request.getContextPath(), "/");
        if (StringUtils.isEmpty(contextPath) || !uri.startsWith(contextPath)) {
            return false;
        }
        String logical = uri.substring(contextPath.length());
        return AiSignUtil.verify(secret, timestamp, nonce, request.getMethod(), logical, payload, sign);
    }

    private static byte[] payload(HttpServletRequest request, byte[] body) {
        if (HttpMethod.GET.name().equalsIgnoreCase(request.getMethod())) {
            String query = request.getQueryString();
            return query == null ? new byte[0] : query.getBytes(StandardCharsets.UTF_8);
        }
        return body;
    }

    private boolean isFresh(String timestamp) {
        if (!StringUtils.isNumeric(timestamp) || timestamp.length() > MAX_TIMESTAMP_DIGITS) {
            return false;
        }
        long skewMillis = Math.abs(System.currentTimeMillis() - Long.parseLong(timestamp));
        return skewMillis <= properties.getMaxSkewSeconds() * 1000L;
    }

    /**
     * 缓存请求体，验签后还能交给 Controller 读取
     */
    static final class CachedBodyRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return in.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public int read() {
                    return in.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() throws IOException {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }
}
