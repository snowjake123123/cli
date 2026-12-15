package com.huake.erp.mail.util;

import cn.hutool.crypto.digest.DigestUtil;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * 邮件内容Hash工具类，专门用于测试邮件内容的hash性能
 * 继承Hutool的HashUtil类，支持从10字符到100M的大数据测试
 * 测试算法：CRC32、MD5、SHA-1、SHA-256、SHA-512
 */
@Slf4j
public class HashUtil extends cn.hutool.core.util.HashUtil {

    // ==================== 邮件内容专用Hash算法（继承Hutool） ====================

    /**
     * CRC32算法 - 快速校验算法，适合大文件（使用继承的Hutool方法）
     */
    public static long crc32Hash(String input) {
        return bkdrHashLong(input);
    }

    /**
     * CRC32算法 - 字节数组版本，用于大数据测试（使用继承的Hutool方法）
     */
    public static long crc32Hash(byte[] data) {
        if (data == null) {
            return 0;
        }
        // 将字节数组转为字符串再计算hash
        return bkdrHash(new String(data, StandardCharsets.UTF_8));
    }

    /**
     * MD5 hash算法 - 128位摘要算法（使用Hutool）
     */
    public static String md5Hash(String input) {
        if (input == null) {
            return null;
        }
        return DigestUtil.md5Hex(input);
    }

    /**
     * MD5 hash算法 - 字节数组版本，用于大数据测试（使用Hutool）
     */
    public static String md5Hash(byte[] data) {
        if (data == null) {
            return null;
        }
        return DigestUtil.md5Hex(data);
    }

    /**
     * SHA-256 hash算法 - 256位安全散列算法（使用Hutool）
     */
    public static String sha256Hash(String input) {
        if (input == null) {
            return null;
        }
        return DigestUtil.sha256Hex(input);
    }

    /**
     * SHA-256 hash算法 - 字节数组版本，用于大数据测试（使用Hutool）
     */
    public static String sha256Hash(byte[] data) {
        if (data == null) {
            return null;
        }
        return DigestUtil.sha256Hex(data);
    }


    /**
     * SHA-1 hash算法
     */
    public static String sha1Hash(String input) {
        if (input == null) {
            return null;
        }
        return DigestUtil.sha1Hex(input);
    }

    /**
     * SHA-1 hash算法 - 字节数组版本
     */
    public static String sha1Hash(byte[] data) {
        if (data == null) {
            return null;
        }
        return DigestUtil.sha1Hex(data);
    }

    /**
     * SHA-512 hash算法
     */
    public static String sha512Hash(String input) {
        if (input == null) {
            return null;
        }
        return DigestUtil.sha512Hex(input);
    }

    /**
     * SHA-512 hash算法 - 字节数组版本
     */
    public static String sha512Hash(byte[] data) {
        if (data == null) {
            return null;
        }
        return DigestUtil.sha512Hex(data);
    }

    /**
     * SHA-224 hash算法 - 字符串版本（使用Hutool）
     * SHA-224是SHA-256的截断版本，输出224位（28字节）
     */
    public static String sha224Hash(String input) {
        if (input == null) {
            return null;
        }

        long startTime = System.nanoTime();
        try {
            String result = DigestUtil.digester("SHA-224").digestHex(input);
            long endTime = System.nanoTime();
            long duration = endTime - startTime;

            // 记录性能日志
            if (duration > 1_000_000) { // 超过1毫秒记录详细日志
                log.debug(String.format("SHA-224哈希计算 - 输入长度: %d字符, 耗时: %.2fms, 结果: %s",
                        input.length(), duration / 1_000_000.0, result));
            } else {
                log.debug(String.format("SHA-224哈希计算 - 输入长度: %d字符, 耗时: %dμs",
                        input.length(), duration / 1000));
            }

            return result;
        } catch (Exception e) {
            long endTime = System.nanoTime();
            long duration = endTime - startTime;
            log.error(String.format("SHA-224哈希计算失败 - 输入长度: %d字符, 耗时: %.2fms, 错误: %s",
                    input.length(), duration / 1_000_000.0, e.getMessage()), e);
            throw e;
        }
    }

    /**
     * SHA-224 hash算法 - 字节数组版本（使用Hutool）
     */
    public static String sha224Hash(byte[] data) {
        if (data == null) {
            return null;
        }

        long startTime = System.nanoTime();
        try {
            String result = DigestUtil.digester("SHA-224").digestHex(data);
            long endTime = System.nanoTime();
            long duration = endTime - startTime;

            // 记录性能日志
            if (duration > 1_000_000) { // 超过1毫秒记录详细日志
                log.debug(String.format("SHA-224哈希计算(字节) - 输入长度: %d字节, 耗时: %.2fms, 结果: %s",
                        data.length, duration / 1_000_000.0, result));
            } else {
                log.debug(String.format("SHA-224哈希计算(字节) - 输入长度: %d字节, 耗时: %dμs",
                        data.length, duration / 1000));
            }

            return result;
        } catch (Exception e) {
            long endTime = System.nanoTime();
            long duration = endTime - startTime;
            log.error(String.format("SHA-224哈希计算失败(字节) - 输入长度: %d字节, 耗时: %.2fms, 错误: %s",
                    data.length, duration / 1_000_000.0, e.getMessage()), e);
            throw e;
        }
    }

    /**
     * BKDR Hash算法 - 继承自Hutool
     */
    public static long bkdrHashLong(String input) {
        if (input == null) {
            return 0;
        }
        return bkdrHash(input);
    }

    /**
     * FNV Hash算法 - 继承自Hutool
     */
    public static long fnvHashLong(String input) {
        if (input == null) {
            return 0;
        }
        return fnvHash(input);
    }

    /**
     * RS Hash算法 - 继承自Hutool
     */
    public static long rsHashLong(String input) {
        if (input == null) {
            return 0;
        }
        return rsHash(input);
    }

    // ==================== 测试数据生成 ====================

    /**
     * 生成指定大小的邮件内容模拟数据
     * 包含常见的邮件元素：头部、正文、HTML标签等
     */
    private static String generateMailContent(int sizeInBytes) {
        StringBuilder sb = new StringBuilder();

        // 邮件头部模拟
        sb.append("From: test@example.com\n");
        sb.append("To: recipient@example.com\n");
        sb.append("Subject: 测试邮件主题 Test Email Subject\n");
        sb.append("Date: ").append(new Date()).append("\n");
        sb.append("Content-Type: text/html; charset=UTF-8\n\n");

        // HTML邮件内容模拟
        sb.append("<html><head><title>邮件内容</title></head><body>");
        sb.append("<h1>这是一封测试邮件</h1>");
        sb.append("<p>邮件正文内容包含中英文混合文本。This is email body content with mixed Chinese and English text.</p>");

        // 填充到指定大小
        String baseContent = "邮件内容填充文本 Email content padding text. 1234567890 ";
        int currentSize = sb.toString().getBytes(StandardCharsets.UTF_8).length;
        int remainingSize = sizeInBytes - currentSize - 20; // 预留结尾标签空间

        if (remainingSize > 0) {
            int baseContentSize = baseContent.getBytes(StandardCharsets.UTF_8).length;
            int repeatCount = remainingSize / baseContentSize;
            int extraBytes = remainingSize % baseContentSize;

            for (int i = 0; i < repeatCount; i++) {
                sb.append(baseContent);
            }

            if (extraBytes > 0) {
                String extra = baseContent.substring(0, Math.min(extraBytes, baseContent.length()));
                sb.append(extra);
            }
        }

        sb.append("</body></html>");
        return sb.toString();
    }

    /**
     * 生成指定大小的字节数组（用于大数据测试）5
     */
    private static byte[] generateLargeData(int sizeInBytes) {
        byte[] data = new byte[sizeInBytes];
        ThreadLocalRandom.current().nextBytes(data);

        // 在数据中插入一些邮件特征字符
        String mailPattern = "From:To:Subject:Content-Type:";
        byte[] patternBytes = mailPattern.getBytes(StandardCharsets.UTF_8);

        for (int i = 0; i < sizeInBytes - patternBytes.length; i += 1024) {
            System.arraycopy(patternBytes, 0, data, i, Math.min(patternBytes.length, sizeInBytes - i));
        }

        return data;
    }

    /**
     * 格式化文件大小显示
     */
    private static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        if (bytes < 1024 * 1024 * 1024) {
            return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        }
        return String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    // ==================== 邮件Hash性能测试 ====================

    /**
     * 测试单个hash函数的性能（字符串版本）
     */
    private static void testStringHashFunction(String name, Function<String, Object> hashFunction,
                                               List<String> testData, int iterations) {
        System.out.println("\n=== 测试 " + name + " ===");

        // 计算总数据大小
        long totalDataSize = testData.stream()
                .mapToLong(s -> s.getBytes(StandardCharsets.UTF_8).length)
                .sum();

        System.out.printf("测试数据: %d个样本, 总大小: %s\n",
                testData.size(), formatSize(totalDataSize));

        // 预热JVM
        for (String data : testData) {
            hashFunction.apply(data);
        }

        long startTime = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            for (String data : testData) {
                hashFunction.apply(data);
            }
        }

        long endTime = System.nanoTime();
        long totalTime = endTime - startTime;
        long totalOperations = (long) iterations * testData.size();
        long totalProcessedBytes = totalDataSize * iterations;

        double avgTimePerOp = (double) totalTime / totalOperations;
        double throughputMBps = (totalProcessedBytes / 1024.0 / 1024.0) / (totalTime / 1_000_000_000.0);

        System.out.printf("总操作数: %d次 (样本数:%d × 迭代次数:%d)\n", totalOperations, testData.size(), iterations);
        System.out.printf("总时间: %.2f ms\n", totalTime / 1_000_000.0);
        System.out.printf("平均每次操作: %.2f ms (%.0f μs)\n", avgTimePerOp / 1_000_000.0, avgTimePerOp / 1000.0);
        System.out.printf("吞吐量: %.2f MB/s\n", throughputMBps);
        System.out.printf("每秒操作数: %.0f ops/sec\n", 1_000_000_000.0 / avgTimePerOp);
    }

    /**
     * 测试单个hash函数的性能（字节数组版本，用于大数据）
     */
    private static void testByteHashFunction(String name, Function<byte[], Object> hashFunction,
                                             List<byte[]> testData, int iterations) {
        System.out.println("\n=== 测试 " + name + " (大数据模式) ===");

        // 计算总数据大小
        long totalDataSize = testData.stream().mapToLong(data -> data.length).sum();

        System.out.printf("测试数据: %d个样本, 总大小: %s\n",
                testData.size(), formatSize(totalDataSize));

        // 预热JVM
        for (byte[] data : testData) {
            hashFunction.apply(data);
        }

        long startTime = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            for (byte[] data : testData) {
                hashFunction.apply(data);
            }
        }

        long endTime = System.nanoTime();
        long totalTime = endTime - startTime;
        long totalOperations = (long) iterations * testData.size();
        long totalProcessedBytes = totalDataSize * iterations;

        double avgTimePerOp = (double) totalTime / totalOperations;
        double throughputMBps = (totalProcessedBytes / 1024.0 / 1024.0) / (totalTime / 1_000_000_000.0);

        System.out.printf("总操作数: %d次 (样本数:%d × 迭代次数:%d)\n", totalOperations, testData.size(), iterations);
        System.out.printf("总时间: %.2f ms\n", totalTime / 1_000_000.0);
        System.out.printf("平均每次操作: %.2f ms (%.0f μs)\n", avgTimePerOp / 1_000_000.0, avgTimePerOp / 1000.0);
        System.out.printf("吞吐量: %.2f MB/s\n", throughputMBps);
        System.out.printf("每秒操作数: %.0f ops/sec\n", 1_000_000_000.0 / avgTimePerOp);
    }

    /**
     * 邮件内容Hash性能测试
     *
     * @param dataSizes  要测试的数据大小数组（字节数）
     * @param dataCount  每个大小的测试数据数量
     * @param iterations 每个测试的迭代次数
     */
    public static void mailHashPerformanceTest(int[] dataSizes, int dataCount, int iterations) {
        System.out.println("========================================");
        System.out.println("邮件内容Hash性能测试开始");
        System.out.println("========================================");
        System.out.printf("测试配置: 数据大小=%s, 每组数据量=%d, 迭代次数=%d\n",
                Arrays.toString(dataSizes), dataCount, iterations);
        System.out.println("测试算法: BKDR, MD5, SHA-1, SHA-224, SHA-256, SHA-512 (继承Hutool)");

        for (int dataSize : dataSizes) {
            System.out.println("\n" + "=".repeat(60));
            System.out.println("测试数据大小: " + formatSize(dataSize));
            System.out.println("=".repeat(60));

            if (dataSize <= 1024 * 1024) { // 1MB以下使用字符串测试
                // 生成邮件内容测试数据
                List<String> testData = new ArrayList<>();
                for (int i = 0; i < dataCount; i++) {
                    testData.add(generateMailContent(dataSize));
                }

                // 测试主要hash函数（继承Hutool）
                testStringHashFunction("BKDR Hash (继承Hutool)", HashUtil::crc32Hash, testData, iterations);
                testStringHashFunction("MD5 (Hutool)", HashUtil::md5Hash, testData, iterations);
                testStringHashFunction("SHA-1 (Hutool)", HashUtil::sha1Hash, testData, iterations);
                testStringHashFunction("SHA-224 (自定义)", HashUtil::sha224Hash, testData, iterations);
                testStringHashFunction("SHA-256 (Hutool)", HashUtil::sha256Hash, testData, iterations);
                testStringHashFunction("SHA-512 (Hutool)", HashUtil::sha512Hash, testData, iterations);

            } else { // 大于1MB使用字节数组测试
                // 生成大数据测试
                List<byte[]> testData = new ArrayList<>();
                for (int i = 0; i < Math.min(dataCount, 10); i++) { // 大数据时减少样本数量
                    testData.add(generateLargeData(dataSize));
                }

                // 测试主要hash函数（字节数组版本，继承Hutool）
                testByteHashFunction("BKDR Hash (继承Hutool)", HashUtil::crc32Hash, testData, Math.min(iterations, 10));
                testByteHashFunction("MD5 (Hutool)", HashUtil::md5Hash, testData, Math.min(iterations, 10));
                testByteHashFunction("SHA-1 (Hutool)", HashUtil::sha1Hash, testData, Math.min(iterations, 10));
                testByteHashFunction("SHA-224 (自定义)", HashUtil::sha224Hash, testData, Math.min(iterations, 10));
                testByteHashFunction("SHA-256 (Hutool)", HashUtil::sha256Hash, testData, Math.min(iterations, 10));
                testByteHashFunction("SHA-512 (Hutool)", HashUtil::sha512Hash, testData, Math.min(iterations, 10));
            }
        }

        System.out.println("\n========================================");
        System.out.println("邮件内容Hash性能测试完成");
        System.out.println("========================================");
    }

    /**
     * 小邮件测试（10字符 - 100KB）
     */
    public static void smallMailTest() {
        int[] dataSizes = {
                10, 50, 100, 500, 1024,           // 10字符 - 10KB
                2 * 1024, 5 * 1024, 10 * 1024,   // 2KB - 10KB
                20 * 1024, 50 * 1024, 100 * 1024 // 20KB - 100KB
        };
        int dataCount = 1000;   // 每组1000个测试样本
        int iterations = 100;   // 每个测试迭代100次

        mailHashPerformanceTest(dataSizes, dataCount, iterations);
    }

    /**
     * 中等邮件测试（100KB - 10MB）
     */
    public static void mediumMailTest() {
        int[] dataSizes = {
                100 * 1024,                    // 100KB
                200 * 1024, 500 * 1024,       // 200KB - 500KB
                1024 * 1024,                   // 1MB
                2 * 1024 * 1024,               // 2MB
                5 * 1024 * 1024,               // 5MB
                10 * 1024 * 1024               // 10MB
        };
        int dataCount = 100;    // 每组100个测试样本
        int iterations = 50;    // 每个测试迭代50次

        mailHashPerformanceTest(dataSizes, dataCount, iterations);
    }

    /**
     * 大邮件测试（10MB - 100MB）
     */
    public static void largeMailTest() {
        int[] dataSizes = {
                10 * 1024 * 1024,              // 10MB
                20 * 1024 * 1024,              // 20MB
                50 * 1024 * 1024,              // 50MB
                100 * 1024 * 1024              // 100MB
        };
        int dataCount = 10;     // 每组10个测试样本
        int iterations = 10;    // 每个测试迭代10次

        mailHashPerformanceTest(dataSizes, dataCount, iterations);
    }

    /**
     * 完整邮件Hash测试（10字符 - 100MB）
     */
    public static void fullMailHashTest() {
        System.out.println("开始完整邮件Hash性能测试...");
        System.out.println("测试范围: 10字符 - 100MB");
        System.out.println("测试算法: BKDR, MD5, SHA-1, SHA-224, SHA-256, SHA-512 (继承Hutool)");

        System.out.println("\n第一阶段: 小邮件测试 (10字符 - 100KB)");
        smallMailTest();

        System.out.println("\n第二阶段: 中等邮件测试 (100KB - 10MB)");
        mediumMailTest();

        System.out.println("\n第三阶段: 大邮件测试 (10MB - 100MB)");
        largeMailTest();

        System.out.println("\n完整邮件Hash性能测试完成！");
    }

    /**
     * 哈希长度对比测试 - 分析使用不同长度哈希作为唯一键的问题
     */
    public static void hashLengthComparisonTest() {
        System.out.println("========================================");
        System.out.println("哈希长度对比测试");
        System.out.println("========================================");

        String[] testInputs = {
                "邮件内容1",
                "邮件内容2",
                "Message-ID: <test1@example.com>",
                "Message-ID: <test2@example.com>",
                "很长的邮件内容包含大量文本和附件信息用于测试哈希碰撞概率",
                "Another long email content with attachments for hash collision testing"
        };

        System.out.println("测试输入数据:");
        for (int i = 0; i < testInputs.length; i++) {
            System.out.printf("%d. %s\n", i + 1, testInputs[i]);
        }

        System.out.println("\n各算法哈希结果对比:");
        System.out.println("算法\t\t长度(位)\t长度(字节)\t长度(字符)\t示例哈希值");
        System.out.println("-".repeat(100));

        for (String input : testInputs) {
            System.out.println("\n输入: " + (input.length() > 30 ? input.substring(0, 30) + "..." : input));

            String md5 = md5Hash(input);
            String sha1 = sha1Hash(input);
            String sha224 = sha224Hash(input);
            String sha256 = sha256Hash(input);
            String sha512 = sha512Hash(input);

            System.out.printf("MD5\t\t128\t\t16\t\t32\t\t%s\n", md5);
            System.out.printf("SHA-1\t\t160\t\t20\t\t40\t\t%s\n", sha1);
            System.out.printf("SHA-224\t\t224\t\t28\t\t56\t\t%s\n", sha224);
            System.out.printf("SHA-256\t\t256\t\t32\t\t64\t\t%s\n", sha256);
            System.out.printf("SHA-512\t\t512\t\t64\t\t128\t\t%s\n", sha512.substring(0, 32) + "...");
        }

        System.out.println("\n========================================");
        System.out.println("哈希长度分析结论:");
        System.out.println("========================================");

        System.out.println("1. 存储空间对比:");
        System.out.println("   - MD5 (32字符):     最小存储空间，但安全性较低");
        System.out.println("   - SHA-1 (40字符):   较小存储空间，但已被认为不安全");
        System.out.println("   - SHA-224 (56字符): 中等存储空间，安全性好");
        System.out.println("   - SHA-256 (64字符): 较大存储空间，安全性很好");
        System.out.println("   - SHA-512 (128字符): 最大存储空间，安全性最好");

        System.out.println("\n2. 碰撞概率对比:");
        System.out.println("   - MD5:    2^64 次操作后50%概率碰撞 (不推荐)");
        System.out.println("   - SHA-1:  2^80 次操作后50%概率碰撞 (不推荐)");
        System.out.println("   - SHA-224: 2^112 次操作后50%概率碰撞 (推荐)");
        System.out.println("   - SHA-256: 2^128 次操作后50%概率碰撞 (推荐)");
        System.out.println("   - SHA-512: 2^256 次操作后50%概率碰撞 (推荐)");

        System.out.println("\n3. 数据库索引影响:");
        System.out.println("   - 较短哈希: 索引更小，查询更快，但碰撞风险高");
        System.out.println("   - 较长哈希: 索引更大，查询稍慢，但碰撞风险极低");

        System.out.println("\n4. 推荐方案:");
        System.out.println("   - 邮件唯一ID: 使用SHA-256 (64字符)");
        System.out.println("     * 安全性足够，碰撞概率极低");
        System.out.println("     * 存储空间合理，性能良好");
        System.out.println("     * 广泛支持，标准化程度高");

        System.out.println("\n5. 混合长度哈希的问题:");
        System.out.println("   ❌ 数据库字段长度不一致，需要使用最大长度");
        System.out.println("   ❌ 索引效率降低，查询性能不稳定");
        System.out.println("   ❌ 应用逻辑复杂，需要处理不同长度");
        System.out.println("   ❌ 维护困难，容易出现兼容性问题");
        System.out.println("   ✅ 建议统一使用SHA-256，避免混合长度");
    }

    /**
     * Hash算法使用示例
     */
    public static void hashExample() {
        String testContent = "这是一封测试邮件内容 This is a test email content.";
        byte[] testData = testContent.getBytes(StandardCharsets.UTF_8);

        System.out.println("Hash算法使用示例 (继承Hutool)");
        System.out.println("========================================");
        System.out.println("测试内容: " + testContent);
        System.out.println("内容大小: " + testData.length + " 字节");
        System.out.println();

        // 测试继承的hash算法
        System.out.println("继承的Hash算法:");
        System.out.println("BKDR Hash: " + bkdrHashLong(testContent));
        System.out.println("FNV Hash:  " + fnvHashLong(testContent));
        System.out.println("RS Hash:   " + rsHashLong(testContent));

        System.out.println("\nDigestUtil算法:");
        System.out.println("MD5:      " + md5Hash(testContent));
        System.out.println("SHA-1:    " + sha1Hash(testContent));
        System.out.println("SHA-224:  " + sha224Hash(testContent));
        System.out.println("SHA-256:  " + sha256Hash(testContent));
        System.out.println("SHA-512:  " + sha512Hash(testContent));

        System.out.println("\n字节数组版本:");
        System.out.println("BKDR Hash: " + crc32Hash(testData));
        System.out.println("MD5:      " + md5Hash(testData));
        System.out.println("SHA-1:    " + sha1Hash(testData));
        System.out.println("SHA-224:  " + sha224Hash(testData));
        System.out.println("SHA-256:  " + sha256Hash(testData));
        System.out.println("SHA-512:  " + sha512Hash(testData));
    }

    /**
     * 主方法，用于直接运行邮件Hash性能测试
     */
    public static void main(String[] args) {
        System.out.println("邮件内容Hash性能测试工具 (继承Hutool)");
        System.out.println("========================================");
        System.out.println("选择测试模式:");
        System.out.println("0. Hash算法使用示例");
        System.out.println("1. 小邮件测试 (10字符 - 100KB)");
        System.out.println("2. 中等邮件测试 (100KB - 10MB)");
        System.out.println("3. 大邮件测试 (10MB - 100MB)");
        System.out.println("4. 完整测试 (10字符 - 100MB) [推荐]");
        System.out.println("5. 自定义测试");
        System.out.println("6. 哈希长度对比测试 [分析不同长度哈希的问题]");

        Scanner scanner = new Scanner(System.in);
        System.out.print("请输入选择 (0-6，直接回车默认选择4): ");
        String choice = scanner.nextLine().trim();

        switch (choice) {
            case "0":
                hashExample();
                break;
            case "1":
                System.out.println("开始小邮件Hash性能测试...");
                smallMailTest();
                break;
            case "2":
                System.out.println("开始中等邮件Hash性能测试...");
                mediumMailTest();
                break;
            case "3":
                System.out.println("开始大邮件Hash性能测试...");
                largeMailTest();
                break;
            case "5":
                customTest(scanner);
                break;
            case "6":
                hashLengthComparisonTest();
                break;
            default:
                System.out.println("开始完整邮件Hash性能测试...");
                fullMailHashTest();
                break;
        }

        scanner.close();
    }

    /**
     * 自定义测试
     */
    private static void customTest(Scanner scanner) {
        System.out.println("自定义测试配置:");

        try {
            System.out.print("请输入测试数据大小(字节，支持K/M后缀，如1K、10M): ");
            String sizeInput = scanner.nextLine().trim();
            int dataSize = parseSize(sizeInput);

            System.out.print("请输入每组测试样本数量 (默认100): ");
            String countInput = scanner.nextLine().trim();
            int dataCount = countInput.isEmpty() ? 100 : Integer.parseInt(countInput);

            System.out.print("请输入迭代次数 (默认50): ");
            String iterInput = scanner.nextLine().trim();
            int iterations = iterInput.isEmpty() ? 50 : Integer.parseInt(iterInput);

            System.out.printf("开始自定义测试: 数据大小=%s, 样本数=%d, 迭代次数=%d\n",
                    formatSize(dataSize), dataCount, iterations);

            mailHashPerformanceTest(new int[]{dataSize}, dataCount, iterations);

        } catch (Exception e) {
            System.out.println("输入格式错误，使用默认配置进行测试");
            fullMailHashTest();
        }
    }

    /**
     * 解析大小字符串（支持K/M后缀）
     */
    private static int parseSize(String sizeStr) {
        sizeStr = sizeStr.toUpperCase().trim();
        if (sizeStr.endsWith("K")) {
            return Integer.parseInt(sizeStr.substring(0, sizeStr.length() - 1)) * 1024;
        } else if (sizeStr.endsWith("M")) {
            return Integer.parseInt(sizeStr.substring(0, sizeStr.length() - 1)) * 1024 * 1024;
        } else {
            return Integer.parseInt(sizeStr);
        }
    }
}
