package com.huake.erp.common.ai;

import lombok.Getter;

/**
 * 调 jh-ai 失败：code 为 jh-ai 错误码（如 AI_POINTS_NOT_ENOUGH），message 可直接展示
 *
 * @author ai
 * @since 2026-11-15
 */
@Getter
public class JhAiException extends RuntimeException {

    /**
     * jh-ai 不可达、未配置场景 Key、系统错误
     */
    public static final String UNAVAILABLE = "AI_UNAVAILABLE";

    /**
     * 场景停用或没有配置
     */
    public static final String SCENE_UNAVAILABLE = "AI_SCENE_UNAVAILABLE";

    /**
     * jh-ai 内部出错（未归类的异常）
     */
    public static final String SYSTEM_ERROR = "AI_SYSTEM_ERROR";

    /**
     * 企业积分不足
     */
    public static final String POINTS_NOT_ENOUGH = "AI_POINTS_NOT_ENOUGH";

    /**
     * 录音会话无效（不存在或已结束）
     */
    public static final String SESSION_INVALID = "AI_SESSION_INVALID";

    private static final long serialVersionUID = 1L;

    /**
     * 错误码
     */
    private final String code;

    /**
     * 构造
     *
     * @param code    错误码
     * @param message 可展示的提示
     */
    public JhAiException(String code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 是否「该 AI 功能暂未开通」（场景停用、草稿或业务没配 Key）
     *
     * @return 是否未开通
     */
    public boolean sceneUnavailable() {
        return SCENE_UNAVAILABLE.equals(code);
    }

    /**
     * 是否企业积分不足
     *
     * @return 是否积分不足
     */
    public boolean pointsNotEnough() {
        return POINTS_NOT_ENOUGH.equals(code);
    }

    /**
     * 是否录音会话无效（不存在或已结束）
     *
     * @return 是否会话无效
     */
    public boolean sessionInvalid() {
        return SESSION_INVALID.equals(code);
    }

    /**
     * 服务不可用
     *
     * @param cause 原因（只记日志）
     * @return 异常
     */
    public static JhAiException unavailable(Throwable cause) {
        JhAiException e = new JhAiException(UNAVAILABLE, "AI 服务暂不可用，请稍后再试");
        if (cause != null) {
            e.initCause(cause);
        }
        return e;
    }
}
