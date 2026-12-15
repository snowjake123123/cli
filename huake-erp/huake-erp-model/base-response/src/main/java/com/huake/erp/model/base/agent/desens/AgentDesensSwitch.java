package com.huake.erp.model.base.agent.desens;

/**
 * Agent 脱敏总开关（底层静态持有，避免基础契约模块反向依赖业务配置模块）。
 *
 * <p>默认开启，符合“所有 CLI 用户统一脱敏、风控白名单不改变脱敏策略”的评审口径。
 * 可通过 JVM 系统属性 {@code -Dagent.desens.enabled=false} 应急关闭；业务配置模块可在启动时
 * 通过 {@link #setEnabled(boolean)} 同步配置中心开关。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public final class AgentDesensSwitch {

    /**
     * 系统属性开关名。
     */
    public static final String ENABLED_PROPERTY = "agent.desens.enabled";

    private static volatile boolean enabled =
            !"false".equalsIgnoreCase(System.getProperty(ENABLED_PROPERTY, "true"));

    private AgentDesensSwitch() {
    }

    /**
     * 当前是否启用 Agent 出口脱敏。
     *
     * @return true 表示对标注字段执行脱敏
     */
    public static boolean isEnabled() {
        return enabled;
    }

    /**
     * 由业务配置模块同步脱敏开关。
     *
     * @param value 是否启用
     */
    public static void setEnabled(boolean value) {
        enabled = value;
    }
}
