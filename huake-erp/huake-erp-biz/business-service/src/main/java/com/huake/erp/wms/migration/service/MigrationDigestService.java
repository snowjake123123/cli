package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONWriter;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/**
 * 历史迁移报文规范化、摘要和稳定操作号服务。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Service
public class MigrationDigestService {

    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();

    private static final char[] BASE32_DIGITS = "abcdefghijklmnopqrstuvwxyz234567".toCharArray();
    /**
     * SHA-256 摘要器线程级复用；digest() 完成后自动复位，避免高频 getInstance 开销。
     */
    private static final ThreadLocal<MessageDigest> SHA_256 = ThreadLocal.withInitial(() -> {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("JDK不支持SHA-256", exception);
        }
    });

    /**
     * 将迁移请求或来源对象转换为稳定 JSON。Map 字段按字典序排序，BigDecimal 使用普通小数表示。
     *
     * <p>性能说明：输出与历史算法逐字节一致。无 BigDecimal 载荷时跳过规范化深拷贝和二次序列化，
     * 直接返回首次排序序列化结果；BigDecimal 出现时仍走完整 stripTrailingZeros 归一链路，
     * 保证跨侧（WMS 独立实现）与已固化摘要的兼容性。</p>
     *
     * @param source 待规范化对象
     * @return 规范化 JSON
     */
    public String canonicalize(Object source) {
        String serialized = JSON.toJSONString(source,
                JSONWriter.Feature.MapSortField,
                JSONWriter.Feature.WriteBigDecimalAsPlain);
        Object parsed = JSON.parse(serialized);
        if (!containsBigDecimal(parsed)) {
            return serialized;
        }
        return JSON.toJSONString(normalize(parsed),
                JSONWriter.Feature.MapSortField,
                JSONWriter.Feature.WriteBigDecimalAsPlain);
    }

    /**
     * 计算对象规范化 JSON 的 SHA-256 摘要。
     *
     * @param source 待摘要对象
     * @return 小写十六进制 SHA-256 摘要
     */
    public String digest(Object source) {
        return sha256Hex(canonicalize(source));
    }

    /**
     * 计算已经固化报文的 SHA-256 摘要，重试时使用该方法避免重新序列化来源。
     *
     * @param canonicalPayload 已固化的规范化报文
     * @return 小写十六进制 SHA-256 摘要
     */
    public String digestPayload(String canonicalPayload) {
        return sha256Hex(canonicalPayload);
    }

    /**
     * 计算迁移请求摘要；请求内的摘要字段不参与自身摘要计算。
     *
     * @param source      迁移请求
     * @param digestField 请求内摘要字段名
     * @return 请求摘要
     */
    public String digestRequest(Object source, String digestField) {
        JSONObject object = JSON.parseObject(JSON.toJSONString(source));
        object.remove(digestField);
        return digestPayload(JSON.toJSONString(object));
    }

    /**
     * 结果摘要的跨服务同构算法（TX-026）：与 WMS MigrationRequestDigestService.digest 完全一致——
     * 双重规范化（MapSortField + BigDecimal stripTrailingZeros）并剔除摘要字段。
     * 仅供成本结果 resultDigest 生成使用，勿迁移其他调用方以免破坏已固化摘要。
     *
     * @param source      成本结果对象
     * @param digestField 摘要字段名
     * @return 规范化摘要
     */
    public String digestRequestCanonical(Object source, String digestField) {
        com.alibaba.fastjson2.JSONObject object = com.alibaba.fastjson2.JSON.parseObject(canonicalize(source));
        object.remove(digestField);
        return digestPayload(canonicalize(object));
    }

    /**
     * 根据稳定前缀和业务身份生成可重放的操作号。
     *
     * @param prefix   操作号短前缀
     * @param identity 操作业务身份
     * @return 小写无填充 Base32 操作号
     */
    public String stableOperationId(String prefix, Object identity) {
        if (prefix == null || prefix.isBlank() || prefix.length() > 10) {
            throw new IllegalArgumentException("迁移操作号前缀长度必须为1到10");
        }
        byte[] digest = sha256Bytes(canonicalize(identity));
        return prefix + ":" + encodeBase32(digest);
    }

    /**
     * 判断解析树中是否包含 BigDecimal；不含时规范化为恒等变换，可直接复用首次序列化结果。
     *
     * @param value 已解析的 JSON 树
     * @return 是否包含 BigDecimal
     */
    private boolean containsBigDecimal(Object value) {
        if (value instanceof BigDecimal) {
            return true;
        }
        if (value instanceof Map<?, ?> map) {
            for (Object item : map.values()) {
                if (containsBigDecimal(item)) {
                    return true;
                }
            }
            return false;
        }
        if (value instanceof Collection<?> collection) {
            for (Object item : collection) {
                if (containsBigDecimal(item)) {
                    return true;
                }
            }
        }
        return false;
    }

    private Object normalize(Object value) {
        if (value instanceof BigDecimal decimal) {
            BigDecimal normalized = decimal.stripTrailingZeros();
            return normalized.scale() < 0 ? normalized.setScale(0) : normalized;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> normalized = new TreeMap<>();
            map.forEach((key, item) -> normalized.put(String.valueOf(key), normalize(item)));
            return normalized;
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(this::normalize).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        }
        return value;
    }

    private String sha256Hex(String value) {
        byte[] digest = sha256Bytes(value);
        char[] result = new char[digest.length * 2];
        for (int index = 0; index < digest.length; index++) {
            int current = digest[index] & 0xff;
            result[index * 2] = HEX_DIGITS[current >>> 4];
            result[index * 2 + 1] = HEX_DIGITS[current & 0x0f];
        }
        return new String(result);
    }

    private byte[] sha256Bytes(String value) {
        return SHA_256.get().digest(value.getBytes(StandardCharsets.UTF_8));
    }

    private String encodeBase32(byte[] source) {
        StringBuilder result = new StringBuilder((source.length * 8 + 4) / 5);
        int buffer = 0;
        int bitsInBuffer = 0;
        for (byte value : source) {
            buffer = (buffer << 8) | (value & 0xff);
            bitsInBuffer += 8;
            while (bitsInBuffer >= 5) {
                bitsInBuffer -= 5;
                result.append(BASE32_DIGITS[(buffer >>> bitsInBuffer) & 0x1f]);
            }
        }
        if (bitsInBuffer > 0) {
            result.append(BASE32_DIGITS[(buffer << (5 - bitsInBuffer)) & 0x1f]);
        }
        return result.toString();
    }
}

