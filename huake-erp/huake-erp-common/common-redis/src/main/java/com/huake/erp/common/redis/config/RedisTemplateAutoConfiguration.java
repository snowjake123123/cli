package com.huake.erp.common.redis.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Instant;

/**
 * Redis统一配置类，确保所有服务使用相同的序列化配置
 *
 * @author 杨海生
 * @since 2025-7-27
 */
@Configuration
@ConditionalOnClass(RedisTemplate.class)
public class RedisTemplateAutoConfiguration {

    /**
     * redisTemplate配置，统一序列化方式
     * 从user-service迁移而来，确保序列化一致性
     *
     * @param connectionFactory Redis连接工厂
     * @param <K> key类型
     * @param <V> value类型
     * @return RedisTemplate实例
     */
    @Bean(name = "redisTemplate")
    @ConditionalOnMissingBean(name = "redisTemplate")
    public <K, V> RedisTemplate<K, V> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<K, V> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(connectionFactory);

        // 创建Jackson序列化器，与user-service保持完全一致
        Jackson2JsonRedisSerializer<?> serializer = createJacksonRedisSerializer();
//        RedisSerializer<?> serializer = new ForyRedisSerializer<>();

        // 设置key序列化器为String
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        // 设置value序列化器为Jackson
        redisTemplate.setValueSerializer(serializer);

        // 设置hash key序列化器为String
        redisTemplate.setHashKeySerializer(new StringRedisSerializer());
        // 设置hash value序列化器为Jackson
        redisTemplate.setHashValueSerializer(serializer);

        redisTemplate.afterPropertiesSet();
        return redisTemplate;
    }

    /**
     * 创建Jackson Redis序列化器
     * 与user-service中的配置完全一致
     *
     * @return Jackson2JsonRedisSerializer实例
     */
    private Jackson2JsonRedisSerializer<Object> createJacksonRedisSerializer() {
        Jackson2JsonRedisSerializer<Object> jackson2JsonRedisSerializer = new Jackson2JsonRedisSerializer<>(Object.class);
        ObjectMapper mapper = new ObjectMapper();

        // 注册Java时间模块
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(Instant.class, new ToStringSerializer());
        mapper.registerModule(javaTimeModule);

        // 设置可见性
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        // 激活默认类型信息
        mapper.activateDefaultTyping(LaissezFaireSubTypeValidator.instance, ObjectMapper.DefaultTyping.NON_FINAL);
        // 配置未知属性不失败
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        jackson2JsonRedisSerializer.setObjectMapper(mapper);
        return jackson2JsonRedisSerializer;
    }
}
