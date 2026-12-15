package com.huake.erp.mail.util;

import cn.hutool.core.util.ZipUtil;
import cn.hutool.core.util.StrUtil;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

public class GzipCompressionTest {

    public static void main(String[] args) {
        new GzipCompressionTest().testGzipPerformance();
    }

    @Test
    public void testGzipPerformance() {
        System.out.printf("%-10s | %-15s | %-15s | %-15s | %-20s | %-20s%n",
                "Size Label", "Orig Bytes", "Comp Bytes", "Ratio", "Comp Time(ms)", "Decomp Time(ms)");
        System.out.println(StrUtil.repeat("-", 100));

        long[] sizes = {
                1L * 1024,              // 1KB
                5L * 1024,              // 5KB
                10L * 1024,             // 10KB
                20L * 1024,             // 20KB
                50L * 1024,             // 50KB
                100L * 1024,            // 100KB
                200L * 1024,            // 200KB
                500L * 1024,            // 500KB
                1L * 1024 * 1024,       // 1MB
                2L * 1024 * 1024,       // 2MB
                5L * 1024 * 1024,       // 5MB
                10L * 1024 * 1024,      // 10MB
                20L * 1024 * 1024       // 20MB
        };

        String[] labels = {
                "1KB", "5KB", "10KB", "20KB", "50KB", "100KB", 
                "200KB", "500KB", "1MB", "2MB", "5MB", "10MB", "20MB"
        };

        for (int i = 0; i < sizes.length; i++) {
            long size = sizes[i];
            String label = labels[i];
            runTest(label, size);
        }
    }

    private void runTest(String label, long targetSizeBytes) {
        String content = generateHtmlContent(targetSizeBytes);
        byte[] originalBytes = content.getBytes(StandardCharsets.UTF_8);

        // Warmup would be ideal but just raw measurement here
        long startComp = System.currentTimeMillis();
        byte[] compressed = ZipUtil.gzip(originalBytes);
        long endComp = System.currentTimeMillis();

        long startDecomp = System.currentTimeMillis();
        byte[] decompressed = ZipUtil.unGzip(compressed);
        long endDecomp = System.currentTimeMillis();
        
        long compTime = endComp - startComp;
        long decompTime = endDecomp - startDecomp;
        double ratio = (double) compressed.length / originalBytes.length * 100;

        System.out.printf("%-10s | %-15d | %-15d | %-14.2f%% | %-20d | %-20d%n",
                label, originalBytes.length, compressed.length, ratio, compTime, decompTime);
    }

    private String generateHtmlContent(long sizeBytes) {
        StringBuilder sb = new StringBuilder((int) sizeBytes + 100);
        String template = "<div class='content'><span>This is a test content for gzip compression benchmark. " +
                "Repeating this string to simulate html content.</span></div>\n";
        
        while (sb.length() < sizeBytes) {
            sb.append(template);
        }
        return sb.substring(0, (int) sizeBytes);
    }
}
