package com.huake.erp.common.tools.exception;

import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.AuthenticationException;

/**
 * Bearer Token Exception
 *
 * @author Liuzy
 * @since 2023-06-30
 */
public class BearerTokenException extends AuthenticationException {

    @Getter
    @Setter
    private int code;

    /**
     * 构造函数
     *
     * @param msg  错误信息
     * @param code 错误编码
     */
    public BearerTokenException(String msg, int code) {
        super(msg);
        this.code = code;
    }
}
