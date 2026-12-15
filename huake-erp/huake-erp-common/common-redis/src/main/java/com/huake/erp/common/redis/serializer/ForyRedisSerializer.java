package com.huake.erp.common.redis.serializer;

import org.apache.fory.Fory;
import org.apache.fory.ThreadLocalFory;
import org.apache.fory.ThreadSafeFory;
import org.apache.fory.config.Language;
import org.apache.fory.logging.LoggerFactory;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

/**
 * 基于Fory的Redis序列化器实现
 * 提供高性能的Java对象序列化和反序列化功能，仅支持简单的设置值和获取值
 * 注意不支持使用increment/decrement操作，也不用set和increment/decrement操作
 *
 * @param <T> 要序列化的对象类型
 * @author 杨海生
 * @since 2025-9-15
 */
public class ForyRedisSerializer<T> implements RedisSerializer<T> {

    private final ThreadSafeFory fory = new ThreadLocalFory(classLoader -> Fory.builder().withLanguage(Language.JAVA)
            .withClassLoader(classLoader).requireClassRegistration(false).build());


    public ForyRedisSerializer() {
        //禁用fory日志
        LoggerFactory.disableLogging();
    }

    /**
     * 将对象序列化为字节数组
     *
     * @param t 要序列化的对象
     * @return 序列化后的字节数组，如果对象为null则返回空字节数组
     * @throws SerializationException 序列化过程中发生错误时抛出
     */
    @Override
    public byte[] serialize(T t) throws SerializationException {
        if (t == null) {
            return new byte[0];
        }
        try {
            return this.fory.serialize(t);
        } catch (Exception ex) {
            throw new SerializationException("Could not serialize: " + ex.getMessage(), ex);
        }
    }

    /**
     * 将字节数组反序列化为对象
     *
     * @param bytes 要反序列化的字节数组
     * @return 反序列化后的对象，如果字节数组为null或空则返回null
     * @throws SerializationException 反序列化过程中发生错误时抛出
     */
    @SuppressWarnings("unchecked")
    @Override
    public T deserialize(byte[] bytes) throws SerializationException {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        try {
            return (T) fory.deserialize(bytes);
        } catch (Exception ex) {
            throw new SerializationException("Could not deserialize: " + ex.getMessage(), ex);
        }
    }
}
