package com.huake.erp.security.agent;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AI Agent 令牌明文的静态加密（AES-GCM），供令牌所有者在「令牌管理」中再次查看
 *
 * <p>密钥只从运行环境读取（{@code agent.token.encrypt-key}，Base64 编码的 16/24/32 字节），不落库。
 * 未配置密钥时不保存密文，令牌仍可正常生成和使用，只是不能再次查看。认证仍只依赖 SHA-256 哈希。</p>
 *
 * @author kian
 * @since 2026-10-21
 */
@Slf4j
@Component
public class AgentTokenCipher {

    /** 密文格式版本前缀，便于后续轮换加密方案 */
    private static final String PREFIX = "v1:";

    /** AES-GCM 认证标签长度（位） */
    private static final int GCM_TAG_BITS = 128;

    /** AES-GCM 随机 IV 长度（字节） */
    private static final int IV_LENGTH = 12;

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private final SecureRandom secureRandom = new SecureRandom();

    /** 解析后的密钥；未配置或格式错误时为 null */
    private final byte[] key;

    public AgentTokenCipher(@Value("${agent.token.encrypt-key:}") String encryptKey) {
        this.key = parseKey(encryptKey);
    }

    /**
     * 加密令牌明文
     *
     * @param plainText 令牌明文
     * @return 密文；未配置密钥或加密失败时返回 null（令牌照常生成，只是不可再次查看）
     */
    public String encrypt(String plainText) {
        if (key == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload);
        } catch (Exception e) {
            log.warn("Agent令牌加密失败，该令牌将不可再次查看: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 解密令牌密文
     *
     * @param cipherText 密文
     * @return 明文；无密文、未配置密钥或解密失败（如密钥已更换）时返回 null
     */
    public String decrypt(String cipherText) {
        if (key == null || cipherText == null || !cipherText.startsWith(PREFIX)) {
            return null;
        }
        try {
            byte[] payload = Base64.getUrlDecoder().decode(cipherText.substring(PREFIX.length()));
            if (payload.length <= IV_LENGTH) {
                return null;
            }
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, payload, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(payload, IV_LENGTH, payload.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("Agent令牌解密失败: {}", e.getMessage());
            return null;
        }
    }

    private static byte[] parseKey(String encryptKey) {
        if (CharSequenceUtil.isBlank(encryptKey)) {
            log.warn("未配置 agent.token.encrypt-key，新生成的 Agent 令牌将不可再次查看");
            return null;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(encryptKey.trim());
            if (bytes.length == 16 || bytes.length == 24 || bytes.length == 32) {
                return bytes;
            }
        } catch (IllegalArgumentException e) {
            // 落到下方统一告警
        }
        log.warn("agent.token.encrypt-key 不是 Base64 编码的 16/24/32 字节密钥，新生成的 Agent 令牌将不可再次查看");
        return null;
    }
}
