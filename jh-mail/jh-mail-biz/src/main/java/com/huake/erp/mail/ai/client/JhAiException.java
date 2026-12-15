package com.huake.erp.mail.ai.client;

import lombok.Getter;

/**
 * 调 jh-ai 失败：code 为 jh-ai 业务码（53xxx）或本服务的「不可用」，msg 可直接展示
 *
 * @author ai
 * @since 2026-11-15
 */
@Getter
public class JhAiException extends RuntimeException {

    /**
     * jh-ai 不可达、未配置密钥等
     */
    public static final int UNAVAILABLE = 53008;

    private static final long serialVersionUID = 1L;

    /**
     * 业务码
     */
    private final int code;

    /**
     * 错误名（如 AI_POINTS_NOT_ENOUGH），用于换算前端旧错误码
     */
    private final String errorName;

    /**
     * 构造
     *
     * @param code      业务码
     * @param errorName 错误名
     * @param message   可展示的提示
     */
    public JhAiException(int code, String errorName, String message) {
        super(message);
        this.code = code;
        this.errorName = errorName;
    }

    /**
     * 服务不可用
     *
     * @param cause 原因（只记日志）
     * @return 异常
     */
    public static JhAiException unavailable(Throwable cause) {
        JhAiException e = new JhAiException(UNAVAILABLE, "AI_UNAVAILABLE", "AI 服务暂不可用，请稍后再试");
        if (cause != null) {
            e.initCause(cause);
        }
        return e;
    }
}
