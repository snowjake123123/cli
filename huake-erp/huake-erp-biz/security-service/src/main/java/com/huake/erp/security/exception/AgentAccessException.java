package com.huake.erp.security.exception;

import com.huake.erp.model.base.response.ErrorCodeModel;
import lombok.Getter;

/**
 * AI Agent 认证/授权失败异常，携带错误码、参数与 HTTP 状态
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
public class AgentAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 错误码 */
    private final transient ErrorCodeModel errorCode;

    /** 错误码参数 */
    private final transient Object[] args;

    /** HTTP 状态码 */
    private final int httpStatus;

    /** 限流时建议客户端等待的秒数（Retry-After），0 表示不设置 */
    private long retryAfterSeconds;

    /**
     * 构造异常
     *
     * @param errorCode  错误码
     * @param httpStatus HTTP 状态码
     * @param args       错误码参数
     */
    public AgentAccessException(ErrorCodeModel errorCode, int httpStatus, Object... args) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
        this.args = args;
    }

    /**
     * 构造限流异常
     *
     * @param errorCode         错误码
     * @param httpStatus        HTTP 状态码
     * @param retryAfterSeconds 建议等待秒数
     * @return 异常
     */
    public static AgentAccessException retryAfter(ErrorCodeModel errorCode, int httpStatus, long retryAfterSeconds) {
        AgentAccessException e = new AgentAccessException(errorCode, httpStatus);
        e.retryAfterSeconds = retryAfterSeconds;
        return e;
    }
}
