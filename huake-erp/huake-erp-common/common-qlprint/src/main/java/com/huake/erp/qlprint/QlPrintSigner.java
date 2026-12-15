package com.huake.erp.qlprint;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * 与久火云印之间的签名（HMAC-SHA256，接入方密钥），各个方向用同一套：接入方调久火云印、久火云印代用户调接入方、完成通知。
 * 被签名的文本（换行连接）：方法（大写）、路径（含查询串）、毫秒时间戳、随机串、请求体的 SHA-256（十六进制，空请求体按空串算）。
 * 防重放（同一随机串只认一次）由调用方用自己的存储做，见 {@link #verify}。
 *
 * @author kian
 * @since 2026-11-06
 */
public final class QlPrintSigner {

    private static final Pattern NONCE = Pattern.compile("[\\w-]{8,64}");
    private static final Pattern TIMESTAMP = Pattern.compile("\\d{1,15}");
    private static final char[] ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String appId;
    private final byte[] secret;

    /**
     * @param appId  在久火云印登记的接入方编码
     * @param secret 接入方密钥
     */
    public QlPrintSigner(String appId, String secret) {
        if (isBlank(appId) || isBlank(secret)) {
            throw new IllegalArgumentException("久火云印接入方编码和密钥不能为空");
        }
        this.appId = appId;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 接入方编码
     *
     * @return 接入方编码
     */
    public String appId() {
        return appId;
    }

    /**
     * 生成签名请求头
     *
     * @param method 方法
     * @param path   路径（含查询串）
     * @param body   请求体（UTF-8 字节），没有时为 null 或空数组
     * @return 请求头（按顺序）
     */
    public Map<String, String> sign(String method, String path, byte[] body) {
        long now = System.currentTimeMillis();
        String nonce = nonce();
        Map<String, String> h = new LinkedHashMap<>();
        h.put(QlPrintProtocol.H_APP, appId);
        h.put(QlPrintProtocol.H_TIMESTAMP, String.valueOf(now));
        h.put(QlPrintProtocol.H_NONCE, nonce);
        h.put(QlPrintProtocol.H_SIGNATURE, hmac(canonical(method, path, now, nonce, body)));
        return h;
    }

    /**
     * 校验对方发来的请求：接入方编码、时间窗口、签名都对，再由 firstSeen 确认随机串没用过
     *
     * @param method    方法
     * @param path      参与签名的路径（含查询串）
     * @param header    取请求头的方法
     * @param body      原始请求体字节（没有时为 null 或空数组）
     * @param firstSeen 随机串第一次出现时返回 true（调用方记下它，保留 {@link QlPrintProtocol#NONCE_TTL_SECONDS} 秒）；签名通过后才调用
     * @return 通过时 true
     */
    public boolean verify(String method, String path, UnaryOperator<String> header, byte[] body, Predicate<String> firstSeen) {
        String app = header.apply(QlPrintProtocol.H_APP);
        String ts = header.apply(QlPrintProtocol.H_TIMESTAMP);
        String nonce = header.apply(QlPrintProtocol.H_NONCE);
        String signature = header.apply(QlPrintProtocol.H_SIGNATURE);
        if (app == null || ts == null || nonce == null || signature == null || !appId.equals(app)
                || !NONCE.matcher(nonce).matches() || !TIMESTAMP.matcher(ts).matches()) {
            return false;
        }
        long timestamp = Long.parseLong(ts);
        if (Math.abs(System.currentTimeMillis() - timestamp) > QlPrintProtocol.MAX_SKEW_MS) {
            return false;
        }
        String expected = hmac(canonical(method, path, timestamp, nonce, body));
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8))) {
            return false;
        }
        return firstSeen.test(nonce);
    }

    /**
     * 被签名的文本（测试和排查用）
     *
     * @param method    方法
     * @param path      路径（含查询串）
     * @param timestamp 毫秒时间戳
     * @param nonce     随机串
     * @param body      请求体
     * @return 换行连接的文本
     */
    static String canonical(String method, String path, long timestamp, String nonce, byte[] body) {
        return String.join("\n", method.toUpperCase(Locale.ROOT), path, String.valueOf(timestamp), nonce, sha256Hex(body == null ? new byte[0] : body));
    }

    String hmac(String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 不可用", e);
        }
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private static String nonce() {
        char[] c = new char[22];
        for (int i = 0; i < c.length; i++) {
            c[i] = ALPHABET[RANDOM.nextInt(ALPHABET.length)];
        }
        return new String(c);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
