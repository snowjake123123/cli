package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.stream.Collectors;

@Getter
@AllArgsConstructor
public enum CapacityUnitEnum {
    MB("MB", 0),
    GB("GB", 1),
    TB("TB", 2),
    PB("PB", 3);

    private final String symbol;
    private final int index;

    // 获取下一个更大的单位
    public CapacityUnitEnum getNext() {
        int nextIndex = this.index + 1;
        return (nextIndex < values().length) ? values()[nextIndex] : this;
    }

    // 获取转换系数
    public BigDecimal getConversionFactor() {
        return BigDecimal.valueOf(1024).pow(this.index);
    }

    // 使用ThreadLocal保证DecimalFormat线程安全
    private static final ThreadLocal<DecimalFormat> DECIMAL_FORMAT =
            ThreadLocal.withInitial(() -> new DecimalFormat("0.00"));

    /**
     * 格式化存储容量，自动转换为最合适的单位(MB, GB, TB, PB)，保留两位小数
     *
     * @param size      存储容量数值，BigDecimal类型
     * @param inputUnit 输入单位，支持MB、GB、TB、PB
     * @return 格式化后的容量字符串，如"2.50 GB"、"1.85 TB"
     * @throws IllegalArgumentException 如果输入单位不支持
     */
    public static String formatStorage(BigDecimal size, String inputUnit) {
        // 查找输入单位
        CapacityUnitEnum unit = Arrays.stream(CapacityUnitEnum.values())
                .filter(u -> u.getSymbol().equals(inputUnit))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("不支持的单位: " + inputUnit +
                                "，支持的单位有: " + Arrays.stream(CapacityUnitEnum.values())
                                .map(CapacityUnitEnum::getSymbol)
                                .collect(Collectors.joining(", "))));

        BigDecimal currentSize = size;
        CapacityUnitEnum currentUnit = unit;

        // 如果当前值大于等于1024，且不是最大单位，则转换为更大的单位
        while (currentSize.compareTo(BigDecimal.valueOf(1024)) >= 0 &&
                currentUnit.getIndex() < CapacityUnitEnum.values().length - 1) {
            currentSize = currentSize.divide(BigDecimal.valueOf(1024), 6, RoundingMode.HALF_UP);
            currentUnit = currentUnit.getNext();
        }
        return DECIMAL_FORMAT.get().format(currentSize) + currentUnit.getSymbol();
    }
}
