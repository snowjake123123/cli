package com.huake.erp.file.util;

import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.List;

/**
 * 文件字节大小单位转换
 *
 * @author xiaokang
 * @since 2024-09-26
 */
@Slf4j
public class FileByteSizeConvert {

    private static final List<String> SIZE_UNIT = Arrays.asList("B", "KB", "MB", "GB", "TB", "PB", "EB", "ZB", "YB");


    // 定义单位和对应的乘数
    private static final double[] MULTIPLIERS = {
            1,
            1024,
            1024 * 1024,
            1024 * 1024 * 1024,
            1024L * 1024 * 1024 * 1024,
            1024L * 1024 * 1024 * 1024 * 1024,
            1024L * 1024 * 1024 * 1024 * 1024 * 1024,
            1024L * 1024 * 1024 * 1024 * 1024 * 1024 * 1024,
            1024L * 1024 * 1024 * 1024 * 1024 * 1024 * 1024 * 1024};


    /**
     * 把可读的文件大小转换为对应的字节数
     */
    public static long parse(String input) {
        double value;
        int index;
        try {
            if (input == null || input.trim().isEmpty()) {
                return 0;
            }

            // 如果没有空格，插入一个空格
            if (!input.contains(" ")) {
                int lastNumberIndex = -1;
                for (int i = 0; i < input.length(); i++) {
                    char c = input.charAt(i);
                    if (Character.isDigit(c) || c == '.' || c == ',') {
                        lastNumberIndex = i;
                    } else {
                        break;
                    }
                }
                if (lastNumberIndex != -1) {
                    input = input.substring(0, lastNumberIndex + 1) + " " + input.substring(lastNumberIndex + 1);
                }
            }

            // 分割输入字符串
            String[] parts = input.split("\\s+");
            if (parts.length != 2) {
                log.warn("Invalid input format: {} ", input);
                return 0L;
            }
            // 移除数值中的逗号
            String valueStr = parts[0].replace(",", "");
            // 解析数值
            value = Double.parseDouble(valueStr);

            // 查找单位
            String unit = parts[1].toUpperCase();
            index = SIZE_UNIT.indexOf(unit);
            if (index == -1) {
                log.error("Unknown unit: {} ", unit);
            }
            // 计算字节数
            return (long) (value * MULTIPLIERS[index]);
        } catch (NumberFormatException e) {
            log.error("NumberFormat error", e);
            return 0L;
        }
    }

    public static void main(String[] args) {
        System.out.println(parse("4 MB"));      // 输出: 4194304
        System.out.println(parse("4MB"));       // 输出: 4194304
        System.out.println(parse("1.5 GB"));    // 输出: 1610612736
        System.out.println(parse("1024 B"));    // 输出: 1024
        System.out.println(parse("4.4 MB"));    // 输出: 4613734
        System.out.println(parse("4.4MB"));     // 输出: 4613734
        System.out.println(parse("1,001 MB"));     // 输出: 4613734
    }


}
