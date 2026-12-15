package com.huake.erp.mail.ai;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.mail.ai.client.JhAiProperties;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ReadListener;
import javax.servlet.ServletException;
import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 邮件 AI 接口的请求体上限：正文再长也到不了这个量，超过的直接拒绝，不让大请求体占内存（邮件服务是小实例）。
 * 声明了长度的按 Content-Length 判断；分块传输的边读边数，超了中断读取。两种情况都返回「内容过长」：
 * 分块传输时中断读取会先被当成「请求体读不了」处理成通用错误，这里在响应还没发出去之前把它换掉。
 *
 * @author ai
 * @since 2026-11-20
 */
@Component
public class MailAiBodyLimitFilter extends OncePerRequestFilter {

    private static final String PATH = ApiUrlConstant.MAIL + "ai/";
    private static final int TOO_LARGE_CODE = 53005;

    private final JhAiProperties properties;

    /**
     * 构造
     *
     * @param properties 配置（上限字节数）
     */
    public MailAiBodyLimitFilter(JhAiProperties properties) {
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().contains(PATH);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long limit = properties.getMaxRequestBytes();
        if (request.getContentLengthLong() > limit) {
            reject(response);
            return;
        }
        if (request.getContentLengthLong() >= 0) {
            chain.doFilter(request, response);
            return;
        }
        LimitedRequest limited = new LimitedRequest(request, limit);
        try {
            chain.doFilter(limited, response);
        } finally {
            if (limited.exceeded && !response.isCommitted()) {
                reject(response);
            }
        }
    }

    private static void reject(HttpServletResponse response) throws IOException {
        // 可能已经写了一半别的错误内容：清掉重来
        response.reset();
        response.setStatus(HttpStatus.PAYLOAD_TOO_LARGE.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(JSON.toJSONString(BaseResult.ofFail(TOO_LARGE_CODE, "内容过长，请删减后再试")));
    }

    /**
     * 没有声明长度的请求：读取时计数
     */
    private static final class LimitedRequest extends HttpServletRequestWrapper {

        private final long limit;
        private boolean exceeded;

        LimitedRequest(HttpServletRequest request, long limit) {
            super(request);
            this.limit = limit;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            ServletInputStream in = super.getInputStream();
            return new ServletInputStream() {
                private long read;

                @Override
                public int read() throws IOException {
                    int b = in.read();
                    if (b >= 0) {
                        count(1);
                    }
                    return b;
                }

                @Override
                public int read(byte[] buf, int off, int len) throws IOException {
                    int n = in.read(buf, off, len);
                    if (n > 0) {
                        count(n);
                    }
                    return n;
                }

                private void count(int n) throws IOException {
                    read += n;
                    if (read > limit) {
                        exceeded = true;
                        throw new IOException("mail ai request body too large");
                    }
                }

                @Override
                public boolean isFinished() {
                    return in.isFinished();
                }

                @Override
                public boolean isReady() {
                    return in.isReady();
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    in.setReadListener(listener);
                }
            };
        }
    }
}
