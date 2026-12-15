package com.huake.erp.model.base.agent.desens;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注 Agent 专用响应字段在 CLI 出口按敏感类型脱敏。
 *
 * <p>仅建议标注 {@code com.huake.erp.crm.vo.agent} 等 Agent 专用契约；网页端使用独立 VO，
 * 不会经过本序列化器。脱敏发生在 Jackson 序列化阶段，不修改内存业务对象，避免掩码覆盖原值
 * 或污染缓存。写请求 VO 的同名字段可复用本注解作为占位回填校验标记。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@JacksonAnnotationsInside
@JsonSerialize(using = AgentMaskJsonSerializer.class)
public @interface AgentMask {

    /**
     * 字段敏感类型。
     *
     * @return 脱敏类型
     */
    AgentSensitiveType value();
}
