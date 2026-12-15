package com.huake.erp.business.util.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.print.annotation.NoFormatBigDecimal;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 序列化时间以及BigDecimal序列化器
 *
 * @author heyangyang
 * @since 2025-01-17
 */
public final class CustomSerializers {

    private CustomSerializers() {
        throw new UnsupportedOperationException("Utility class, cannot be instantiated");
    }

    // 日期序列化器
    public static class DateSerializer extends JsonSerializer<Date> {
        private static final SimpleDateFormat FORMATTER = new SimpleDateFormat("yyyy-MM-dd");

        @Override
        public void serialize(Date value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            String formattedDate = FORMATTER.format(value);
            gen.writeString(formattedDate);
        }
    }

    // BigDecimal序列化器
    public static class BigDecimalSerializer extends JsonSerializer<BigDecimal> implements ContextualSerializer {
        // 小数保留位数
        private final Integer decimalDigit;
        // 是否补零
        private final Boolean zeroSwitch;

        private Boolean skipFormatting = false; // 是否跳过格式化


        // 构造函数，接收小数位数
        public BigDecimalSerializer(Integer decimalDigit, Boolean zeroSwitch) {
            this.decimalDigit = decimalDigit;
            this.zeroSwitch = zeroSwitch;
        }

        // 私有构造函数用于创建带 skipFormatting 标志的新实例
        private BigDecimalSerializer(Integer decimalDigit, Boolean zeroSwitch, Boolean skipFormatting) {
            this.decimalDigit = decimalDigit;
            this.zeroSwitch = zeroSwitch;
            this.skipFormatting = skipFormatting;
        }

        @Override
        public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value != null) {

                if (skipFormatting) {
                    // 不格式化输出
                    gen.writeString(value.stripTrailingZeros().toPlainString());
                    return;
                }

                String formatVal = value.stripTrailingZeros().toPlainString();
                if (Boolean.TRUE.equals(zeroSwitch) && decimalDigit != NumberConstants.ZERO) {
                    // 判断是否包含小数点
                    int dotIndex = formatVal.indexOf('.');
                    if (dotIndex == -1) {
                        // 如果没有小数点，直接补0
                        formatVal = formatVal + "." + "0".repeat(decimalDigit);
                    } else {
                        // 如果有小数点，计算小数部分的长度
                        int decimalPlaces = formatVal.length() - dotIndex - 1;
                        if (decimalPlaces < decimalDigit) {
                            // 不足时补零
                            formatVal = formatVal + "0".repeat(decimalDigit - decimalPlaces);
                        }
                    }
                }
                gen.writeString(formatVal);
            } else {
                gen.writeNull();
            }
        }

        /**
         * Jackson 调用此方法来创建字段级别的序列化器实例
         */
        @Override
        public JsonSerializer<?> createContextual(SerializerProvider prov, BeanProperty property) {
            if (property != null) {
                // ✅ 使用 getAnnotation 正确获取字段上的注解
                NoFormatBigDecimal annotation = property.getAnnotation(NoFormatBigDecimal.class);
                if (annotation != null) {
                    return new BigDecimalSerializer(this.decimalDigit, this.zeroSwitch, true);
                }
            }
            return this;
        }
    }

}
