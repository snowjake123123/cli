package com.huake.erp.wecom.security;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WecomErrorCode;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 对企微Secret和回调密钥进行静态加密保存。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Component
public class WecomSecretCipher {

    /**
     * 静态密文格式版本前缀，便于后续平滑轮换加密方案。
     */
    private static final String PREFIX = "v1:";
    /**
     * AES-GCM认证标签长度，单位为位。
     */
    private static final int GCM_TAG_BITS = 128;
    /**
     * AES-GCM随机IV长度，单位为字节。
     */
    private static final int IV_LENGTH = 12;

    /**
     * 生成每次加密所需随机IV的安全随机数源。
     */
    private final SecureRandom secureRandom = new SecureRandom();
    /**
     * Base64编码的AES主密钥，仅从运行环境读取，绝不落库。
     */
    private final String masterKey;
    /**
     * 当前主密钥版本，随密文记录保存以支持后续密钥轮换。
     */
    @Getter
    private final String keyVersion;

    public WecomSecretCipher(@Value("${wecom.secret-encryption-key:}") String masterKey,
                             @Value("${wecom.secret-key-version:v1}") String keyVersion) {
        this.masterKey = masterKey;
        this.keyVersion = keyVersion;
    }

    /**
     * 使用AES-GCM加密Secret、回调Token和EncodingAESKey等敏感配置。
     */
    public String encrypt(String plainText) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new javax.crypto.spec.SecretKeySpec(key(), "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException(WecomErrorCode.SECRET_ENCRYPT_FAILED, e);
        }
    }

    /**
     * 解密本系统保存的企微敏感配置，不适用于企微回调报文。
     */
    public String decrypt(String ciphertext) {
        try {
            if (ciphertext == null || !ciphertext.startsWith(PREFIX)) {
                throw new ServiceException(WecomErrorCode.SECRET_DECRYPT_FAILED);
            }
            byte[] payload = Base64.getUrlDecoder().decode(ciphertext.substring(PREFIX.length()));
            if (payload.length <= IV_LENGTH) {
                throw new ServiceException(WecomErrorCode.SECRET_DECRYPT_FAILED);
            }
            byte[] iv = new byte[IV_LENGTH];
            byte[] encrypted = new byte[payload.length - IV_LENGTH];
            System.arraycopy(payload, 0, iv, 0, IV_LENGTH);
            System.arraycopy(payload, IV_LENGTH, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new javax.crypto.spec.SecretKeySpec(key(), "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException(WecomErrorCode.SECRET_DECRYPT_FAILED, e);
        }
    }

    private byte[] key() {
        if (masterKey == null || masterKey.isBlank()) {
            throw new ServiceException(WecomErrorCode.SECRET_KEY_NOT_CONFIGURED);
        }
        try {
            byte[] key = Base64.getDecoder().decode(masterKey);
            if (key.length != 16 && key.length != 24 && key.length != 32) {
                throw new ServiceException(WecomErrorCode.SECRET_KEY_INVALID);
            }
            return key;
        } catch (ServiceException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw new ServiceException(WecomErrorCode.SECRET_KEY_INVALID, e);
        }
    }

    public static void main(String[] args) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);

        String base64Key = Base64.getEncoder().encodeToString(key);
        System.out.println(base64Key);
    }
}
