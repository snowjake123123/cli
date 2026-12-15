package com.huake.erp.business.util.converter;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.huake.erp.business.util.serializer.CustomSerializers;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 自定义格式
 *
 * @author heyangyang
 * @since 2025-01-17
 */
public class JsonConverter {

    // 1. 使用 Map 作为缓存池
    private static final Map<String, ObjectMapper> CACHE = new ConcurrentHashMap<>();

    // 2. 提取公共的 Null 序列化器（单例复用）
    private static final JsonSerializer<Object> EMPTY_STRING_SERIALIZER = new JsonSerializer<>() {
        @Override
        public void serialize(Object value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            gen.writeString("");
        }
    };

    /**
     * 获取 ObjectMapper (带缓存)
     */
    public static ObjectMapper getObjectMapper(Integer decimalDigit, Boolean zeroSwitch) {
        // 生成缓存 Key，例如 "2_true" 或 "4_false"
        String cacheKey = decimalDigit + "_" + zeroSwitch;

        // computeIfAbsent: 线程安全地“如果没有则计算并存入，如果有则直接返回”
        return CACHE.computeIfAbsent(cacheKey, key -> createMapper(decimalDigit, zeroSwitch));
    }

    // 私有的创建方法，仅在缓存未命中时调用
    private static ObjectMapper createMapper(Integer decimalDigit, Boolean zeroSwitch) {
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();

        // 动态参数配置
        module.addSerializer(Date.class, new CustomSerializers.DateSerializer());
        module.addSerializer(BigDecimal.class, new CustomSerializers.BigDecimalSerializer(decimalDigit, zeroSwitch));

        // 通用 Null 处理配置
        module.setSerializerModifier(new BeanSerializerModifier() {
            @Override
            public List<BeanPropertyWriter> changeProperties(SerializationConfig config, BeanDescription beanDesc, List<BeanPropertyWriter> beanProperties) {
                for (BeanPropertyWriter writer : beanProperties) {
                    if (writer.getType().isTypeOrSubTypeOf(String.class)) {
                        writer.assignNullSerializer(EMPTY_STRING_SERIALIZER);
                    }
                }
                return beanProperties;
            }
        });

        mapper.registerModule(module);
        return mapper;
    }
}
