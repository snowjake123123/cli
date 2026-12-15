package com.huake.erp.common.tools.util;

import com.alibaba.ttl.TransmittableThreadLocal;
import lombok.extern.slf4j.Slf4j;


/**
 * token 内存存储策略，线程安全单例模式实现
 *
 * @author Liuzy
 * @since 2023-09-19
 */
@Slf4j
public final class ThreadTokenStoreStrategy {


    private static volatile ThreadTokenStoreStrategy instance;
    private static final TransmittableThreadLocal<String> CONTEXT_REQUEST = new TransmittableThreadLocal<>();

    private ThreadTokenStoreStrategy() {

    }

    public static ThreadTokenStoreStrategy getInstance() {
        if (instance == null) {
            synchronized (ThreadTokenStoreStrategy.class) {
                if (instance == null) {
                    instance = new ThreadTokenStoreStrategy();
                }
            }
        }
        return instance;
    }

    public void clearContext() {
        CONTEXT_REQUEST.remove();
    }

    public void setCurrentRequest(String token) {
        CONTEXT_REQUEST.set(token);
    }

    public String getCurrentRequest() {
        String token = CONTEXT_REQUEST.get();
        if (token == null) {
            token = createEmptyCurrentRequest();
            CONTEXT_REQUEST.set(token);
        }
        return token;
    }

    public String createEmptyCurrentRequest() {
        return "";
    }
}
