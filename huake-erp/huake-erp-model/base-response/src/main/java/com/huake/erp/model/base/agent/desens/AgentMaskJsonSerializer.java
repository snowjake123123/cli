package com.huake.erp.model.base.agent.desens;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;

import java.io.IOException;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * {@link AgentMask} 字段的 Jackson 序列化器。
 *
 * <p>序列化阶段按类型输出掩码，不修改原对象；脱敏总开关关闭或字段未标注时保持原始输出。
 * 支持字符串与字符串集合/数组字段，其余类型退回 Jackson 默认序列化。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public class AgentMaskJsonSerializer extends JsonSerializer<Object> implements ContextualSerializer {

    /**
     * 当前序列化器绑定的敏感类型；无注解上下文时为 null。
     */
    private final AgentSensitiveType type;

    /**
     * Jackson 实例化使用的无参构造。
     */
    public AgentMaskJsonSerializer() {
        this(null);
    }

    private AgentMaskJsonSerializer(AgentSensitiveType type) {
        this.type = type;
    }

    @Override
    public void serialize(Object value, JsonGenerator generator, SerializerProvider serializers)
            throws IOException {
        if (value == null) {
            generator.writeNull();
            return;
        }
        if (!AgentDesensSwitch.isEnabled() || type == null) {
            generator.writeObject(value);
            return;
        }
        if (value instanceof String text) {
            generator.writeString(AgentDataMasker.mask(text, type));
            return;
        }
        if (value instanceof Collection<?> collection) {
            List<Object> masked = new ArrayList<>(collection.size());
            for (Object element : collection) {
                masked.add(maskElement(element));
            }
            generator.writeObject(masked);
            return;
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            List<Object> masked = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                masked.add(maskElement(Array.get(value, i)));
            }
            generator.writeObject(masked);
            return;
        }
        generator.writeObject(value);
    }

    @Override
    public JsonSerializer<?> createContextual(SerializerProvider serializers, BeanProperty property) {
        AgentMask annotation = property == null ? null : property.getAnnotation(AgentMask.class);
        if (annotation == null) {
            return this;
        }
        return new AgentMaskJsonSerializer(annotation.value());
    }

    /**
     * 掩码集合元素；非字符串元素原样保留。
     *
     * @param element 元素值
     * @return 掩码后的元素或原值
     */
    private Object maskElement(Object element) {
        if (element instanceof String text) {
            return AgentDataMasker.mask(text, type);
        }
        return element;
    }
}
