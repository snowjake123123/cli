package com.huake.erp.common.tools.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * jh-ai 服务间签名（DES-0003 interface-internal.md §0）：主服务调 jh-ai 签名、jh-ai 调主服务验签共用。
 * <p>
 * 签名 = hex(HMAC-SHA256(secret, ts \n nonce \n METHOD \n path \n hex(SHA-256(payload))))，payload 为请求体字节，GET 为 query 原文
 *
 * @author ai
 * @since 2026-11-16
 */
public final class AiSignUtil {

    /**
     * 调用方编码
     */
    public static final String HEADER_APP = "X-AI-App";
    /**
     * 毫秒时间戳
     */
    public static final String HEADER_TIMESTAMP = "X-AI-Timestamp";
    /**
     * 随机串
     */
    public static final String HEADER_NONCE = "X-AI-Nonce";
    /**
     * 签名
     */
    public static final String HEADER_SIGN = "X-AI-Sign";

    private AiSignUtil() {
    }

    /**
     * 计算签名
     *
     * @param secret  密钥
     * @param ts      毫秒时间戳
     * @param nonce   随机串
     * @param method  HTTP 方法
     * @param path    路径，不含 query
     * @param payload 请求体或 query 原文字节
     * @return 小写十六进制签名
     */
    public static String sign(String secret, String ts, String nonce, String method, String path, byte[] payload) {
        try {
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(payload));
            String text = ts + "\n" + nonce + "\n" + method.toUpperCase() + "\n" + path + "\n" + hash;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("签名算法不可用", e);
        }
    }

    /**
     * 验签（常量时间比较）
     *
     * @param secret  密钥
     * @param ts      毫秒时间戳
     * @param nonce   随机串
     * @param method  HTTP 方法
     * @param path    路径
     * @param payload 请求体或 query 原文字节
     * @param sign    对方给的签名
     * @return 是否一致
     */
    public static boolean verify(String secret, String ts, String nonce, String method, String path, byte[] payload,
                                 String sign) {
        return sign != null && MessageDigest.isEqual(sign(secret, ts, nonce, method, path, payload)
                .getBytes(StandardCharsets.UTF_8), sign.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }
}
