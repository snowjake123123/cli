package com.huake.erp.mail.util;

import com.huake.erp.mail.entity.MailAddressVerifyRecord;

import java.util.List;

/**
 * 邮箱地址有效性校验（已废弃）。
 *
 * <p>原实现依赖 checkeremail.com 的旧版同步接口（getChan + ch/hl/frm/em 直传 + HTML span 解析），
 * 该站点已改版为「验证码（Cloudflare Turnstile）+ 异步任务轮询」模式，服务端无法稳定对接，
 * 故改为委托自建校验实现（语法 + MX + SMTP RCPT TO 探测）。
 *
 * @author xiaokang
 * @since 2025-05-13
 * @deprecated 请使用 {@link MxSmtpEmailVerifier}
 */
@Deprecated
public final class EmailCheckerParser {

    private EmailCheckerParser() {
    }

    /**
     * 批量校验邮箱地址有效性
     *
     * @param verifyVos 待校验记录
     * @see MxSmtpEmailVerifier#doVerify(List)
     */
    public static void doVerify(List<MailAddressVerifyRecord> verifyVos) {
        MxSmtpEmailVerifier.doVerify(verifyVos);
    }
}
