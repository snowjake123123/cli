package com.huake.erp.model.base.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.Objects;

/**
 * BigDecimal 序列化
 *
 * @author xiaokang
 * @since 2023-10-09
 */
@Slf4j
public class BigDecimalSerializer extends JsonSerializer<BigDecimal> implements ContextualSerializer {

    /**
     * 默认保留7位小数
     */
    private String scale = "0.0000000";

    @Override
    public void serialize(BigDecimal value, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
        if (value == null) {
            jsonGenerator.writeString(scale);
        } else {
            jsonGenerator.writeString(new DecimalFormat(scale).format(value));
        }
    }

    @Override
    public JsonSerializer<?> createContextual(SerializerProvider serializerProvider, BeanProperty beanProperty)
            throws JsonMappingException {
        if (beanProperty != null && Objects.equals(beanProperty.getType().getRawClass(), BigDecimal.class)) {
            BigDecimalSerializer bigDecimalSerializer = new BigDecimalSerializer();
            BigDecimalCustomize annotation = beanProperty.getAnnotation(BigDecimalCustomize.class);
            if (annotation != null) {
                // 仅直接小数字段使用字段精度，不将容器属性的类型套用到容器内的小数值。
                bigDecimalSerializer.scale = "0." + "0".repeat(Math.max(0, annotation.scale()));
            }
            return bigDecimalSerializer;
        }
        // Map、集合内的小数及根值继续使用默认小数格式，不能返回容器或空值序列化器。
        return this;
    }

}

