package com.huake.erp.security.service;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.IdUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.security.model.LoginCaptchaVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 登录人机验证码服务（安全报告 P0-4 后续加固，方案二）。
 *
 * <p>登录前场景无法复用 jh-risk 的验证码体系（其校验接口依赖登录态用户上下文），
 * 故在主服务自实现：图形验证码生成 + Redis 一次性存储 + 校验后立即删除。</p>
 *
 * <p>关键口径：<b>验证码校验失败不计入密码错误次数</b>——防止攻击者通过刷验证码
 * 堆高失败计数、把账号锁死（账号 DoS）。验证码只由 {@link LoginAttemptService}
 * 的失败计数阈值触发。</p>
 *
 * <p>Redis 结构：{@code jh_erp:ten:login_captcha:{captchaId}} → 验证码答案（小写），TTL 300 秒。</p>
 *
 * @author workbuddy
 * @since 2026-11-04
 */
@Slf4j
@Component
public class LoginCaptchaService {

    /** 验证码有效期（秒） */
    private static final long CAPTCHA_TTL_SECONDS = 300;

    /** 图片宽度（像素） */
    private static final int IMAGE_WIDTH = 130;

    /** 图片高度（像素） */
    private static final int IMAGE_HEIGHT = 44;

    /** 验证码字符数 */
    private static final int CODE_LENGTH = 4;

    /**
     * 生成图片验证码并写入 Redis。
     *
     * @return 验证码 ID + base64 图片
     */
    public LoginCaptchaVo generate() {
        LineCaptcha captcha = CaptchaUtil.createLineCaptcha(IMAGE_WIDTH, IMAGE_HEIGHT, CODE_LENGTH, 30);
        String captchaId = IdUtil.fastSimpleUUID();
        // 统一小写存储，校验时忽略大小写
        RedisUtil.strSet(SecCacheKey.LOGIN_CAPTCHA + captchaId, captcha.getCode().toLowerCase(), CAPTCHA_TTL_SECONDS);
        return new LoginCaptchaVo(captchaId, captcha.getImageBase64Data());
    }

    /**
     * 校验验证码（一次性：无论成败立即删除，防重放）。
     *
     * @param captchaId 验证码会话 ID
     * @param code      用户输入
     * @return true=校验通过
     */
    public boolean verify(String captchaId, String code) {
        if (CharSequenceUtil.isBlank(captchaId) || CharSequenceUtil.isBlank(code)) {
            return false;
        }
        String key = SecCacheKey.LOGIN_CAPTCHA + captchaId.trim();
        try {
            Object expected = RedisUtil.strGet(key);
            // 先删后比：一次性使用，防止同一验证码反复试错
            RedisUtil.delete(key);
            return expected != null && String.valueOf(expected).equalsIgnoreCase(code.trim());
        } catch (Exception e) {
            log.error("校验登录验证码失败: captchaId={}", captchaId, e);
            return false;
        }
    }
}
