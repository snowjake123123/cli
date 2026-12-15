package com.huake.erp.common.redis.exception;

/**
 * redis 异常
 *
 * @author xiaokang
 * @since 2023-03-21
 */
public class RedisClientException extends RuntimeException {


    /**
     * @param message 异常消息
     */
    public RedisClientException(String message) {
        super(message);
    }


    /**
     * e
     *
     * @param message 异常消息
     * @param cause   异常栈
     */
    public RedisClientException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * 提高性能
     *
     * @return Throwable
     */
    @Override
    public Throwable fillInStackTrace() {
        return this;
    }


}
