package com.huake.erp.common.tools.exception;

import com.huake.erp.model.base.response.IResultCode;
import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.AuthenticationException;

import java.io.Serial;

/**
 * 账号信息异常
 *
 * @author Liuzy
 * @since 2023-06-30
 */
@Getter
public class AccountException extends AuthenticationException {
    @Serial
    private static final long serialVersionUID = -8299986589239534878L;

    @Setter
    private int code;

    private String[] params;

    /**
     * Constructs an AuthenticationException with the specified message and root cause.
     *
     * @param msg   the detail message
     * @param cause cause – the root cause
     */
    public AccountException(String msg, Throwable cause) {
        super(msg, cause);
    }

    /**
     * Constructs an AuthenticationException with the specified message and root cause.
     *
     * @param msg the detail message
     */
    public AccountException(String msg, int code) {
        super(msg);
        this.code = code;
    }

    /**
     * 构造函数
     *
     * @param resultCode 错误码
     */
    public AccountException(IResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }


    /**
     * 构造函数
     *
     * @param resultCode 错误码
     */
    public AccountException(IResultCode resultCode, String... params) {
        super(resultCode.getMessage());
        this.params = params;
        this.code = resultCode.getCode();
    }

    public AccountException(String msg) {
        super(msg);
        this.code = 500;
    }
}
