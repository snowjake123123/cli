package com.huake.erp.model.system.util;

import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * 业务熵值生成工具类
 *
 * @author xiaokang
 * @since 2025-06-11
 */
public class SecureBusinessEntropy {
    private static final char[] BASE36_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    /**
     * SecureBusinessEntropy
     *
     * @param tenantId  租户ID
     * @param orderType 订单类型
     * @param orderId   订单ID
     * @return 6位Base36业务熵值
     */
    public static String generate(long tenantId, int orderType, long orderId) {
        // 1. 构建输入字符串
        String input = String.format("%d|%d|%d", tenantId, orderType, orderId);

        // 2. 双重哈希混淆
        long hash1 = crc32Hash(input);
        long hash2 = fastHash(input);

        // 3. 组合哈希值
        long combined = (hash1 << 32) | (hash2 & 0xFFFFFFFFL);

        // 4. 转换为6位Base36
        return toBase36(combined, 6);
    }

    // CRC32快速哈希
    private static long crc32Hash(String input) {
        CRC32 crc = new CRC32();
        crc.update(input.getBytes(StandardCharsets.UTF_8));
        return crc.getValue();
    }

    // 自定义快速哈希
    private static long fastHash(String input) {
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
        long hash = 0x84222325L;

        for (byte b : bytes) {
            hash ^= (long) b & 0xFF; // 确保为无符号字节
            hash = (hash << 13) | (hash >>> 51);
            hash *= 0x2545F4914F6CDD1DL; // 使用一个大的质数
        }
        return hash;
    }

    /**
     * 将长整型值转换为Base36字符串
     *
     * @param value  需要转换的数值
     * @param length 结果字符串长度
     * @return 转换后的Base36字符串
     */
    private static String toBase36(long value, int length) {
        char[] chars = new char[length];
        long current = value;
        for (int i = length - 1; i >= 0; i--) {
            if (current == 0) {
                chars[i] = '0'; // 填充0
            } else {
                // 无符号余数
                int remainder = (int) Long.remainderUnsigned(current, 36);
                chars[i] = BASE36_CHARS[remainder];
                current = Long.divideUnsigned(current, 36);
            }
        }
        return new String(chars);
    }

    public static void main(String[] args) {
        long tenantId = 1922569595434782720L; // 雪花ID
        int orderType = 13;
        long orderId = 1768466075917881348L; // 雪花ID
        String orderCode = generate(tenantId, orderType, orderId);
        System.out.println(orderCode);
    }
}