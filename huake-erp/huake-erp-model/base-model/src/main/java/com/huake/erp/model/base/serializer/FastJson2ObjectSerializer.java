package com.huake.erp.model.base.serializer;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;

/**
 * 专门处理 FastJSON2 对象的序列化器，确保其中的 BigDecimal 能够正确序列化
 */
public class FastJson2ObjectSerializer extends JsonSerializer<Object> {

    @Override
    public void serialize(Object value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (value == null) {
            gen.writeNull(); // 对于 null 值，直接写 JSON 的 null
            return;
        }

        // 首先专门处理 BigDecimal，避免精度问题
        if (value instanceof BigDecimal bigDecimal) {
            try {
                // 方式1：直接写入数字，Jackson会处理BigDecimal到JSON数值的转换
                gen.writeNumber(bigDecimal);
            } catch (Exception e) {
                // 如果直接写入失败，尝试转换为字符串（避免精度丢失）
                try {
                    // 方式2：写入字符串格式的数字
                    gen.writeString(bigDecimal.toPlainString());
                } catch (Exception e2) {
                    // 方式3：作为对象写入
                    gen.writeStartObject();
                    gen.writeStringField("value", bigDecimal.toPlainString());
                    gen.writeEndObject();
                }
            }
            return;
        }

        // 检查是否为基本数据类型或 Number（包括 BigDecimal），直接输出
        if (isBasicTypeOrNumber(value)) {
            gen.writeObject(value); // Jackson 会处理 Number 到 JSON 数值的转换
            return;
        }

        // 处理 JSONObject
        if (value instanceof JSONObject) {
            JSONObject jsonObject = (JSONObject) value;
            gen.writeStartObject();

            for (Map.Entry<String, Object> entry : jsonObject.entrySet()) {
                String key = entry.getKey();
                Object val = entry.getValue();

                // 确保键不为null
                if (key != null) {
                    gen.writeFieldName(key);

                    // 递归处理嵌套对象
                    serialize(val, gen, serializers);
                }
            }

            gen.writeEndObject();
        } else if (value instanceof JSONArray) {
            // 处理 JSONArray
            JSONArray jsonArray = (JSONArray) value;
            gen.writeStartArray();

            for (Object item : jsonArray) {
                serialize(item, gen, serializers);
            }

            gen.writeEndArray();
        } else if (value instanceof Map) {
            // 处理其他 Map 和 Collection
            Map<?, ?> map = (Map) value;
            gen.writeStartObject();

            for (Map.Entry<?, ?> entry : map.entrySet()) {
                Object key = entry.getKey();
                Object val = entry.getValue();
                if (key != null) {
                    gen.writeFieldName(key.toString());
                    serialize(val, gen, serializers);
                }
            }

            gen.writeEndObject();
        } else if (value instanceof Collection) {
            Collection<?> collection = (Collection<?>) value;
            gen.writeStartArray();

            for (Object item : collection) {
                serialize(item, gen, serializers);
            }

            gen.writeEndArray();
        } else {
            // 对于其他类型，使用默认序列化
            gen.writeObject(value);
        }
    }

    /**
     * 判断是否为基本数据类型
     */
    private boolean isBasicTypeOrNumber(Object value) {
        if (value == null) {
            return true;
        }

        Class<?> clazz = value.getClass();
        return clazz.isPrimitive() ||
                clazz == String.class ||
                clazz == Boolean.class ||
                clazz == Character.class ||
                Number.class.isAssignableFrom(clazz) ||  // 包括 BigDecimal, Integer, Long, Double 等
                value instanceof Enum;
    }
}