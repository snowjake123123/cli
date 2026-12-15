package com.huake.erp.print.auth;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.print.client.QlPrintProperties;
import com.huake.erp.qlprint.QlPrintProtocol;
import com.huake.erp.qlprint.QlPrintSigner;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * ERP 这一侧的签名：算法在共用包 common-qlprint（{@link QlPrintSigner}，与管理后台、久火云印同一套），
 * 这里只接上 ERP 的配置、请求路径和 Redis 防重放。
 * 路径：调久火云印时是完整路径（含查询串）；久火云印调 ERP 时是接入方基础地址（…/print-v2）之后的部分，例如 /qp/auth。
 *
 * @author kian
 * @since 2026-11-02
 */
@Component
public class QpSignature {

    private static final String NONCE_KEY = "print:qp:nonce:";
    /** 接入方基础地址的结尾，签名路径从它之后开始 */
    private static final String BASE_MARK = "/print-v2";

    @Resource
    private QlPrintProperties properties;

    /**
     * 当前配置的签名器
     *
     * @return 签名器；没配置时为 null
     */
    public QlPrintSigner signer() {
        return properties.enabled() ? new QlPrintSigner(properties.getAppId(), properties.getAppSecret()) : null;
    }

    /**
     * 校验久火云印发来的请求
     *
     * @param request 请求
     * @param body    原始请求体字节（GET 为空数组）
     * @return 通过时 true
     */
    public boolean verify(HttpServletRequest request, byte[] body) {
        QlPrintSigner signer = signer();
        String uri = request.getRequestURI();
        int at = uri.indexOf(BASE_MARK);
        if (signer == null || at < 0) {
            return false;
        }
        String path = uri.substring(at + BASE_MARK.length()) + (request.getQueryString() == null ? "" : "?" + request.getQueryString());
        // 签名通过后再记随机串，避免伪造请求占满
        return signer.verify(request.getMethod(), path, request::getHeader, body,
                nonce -> Boolean.TRUE.equals(RedisUtil.strSetIfAbsent(NONCE_KEY + nonce, "1", QlPrintProtocol.NONCE_TTL_SECONDS)));
    }
}
