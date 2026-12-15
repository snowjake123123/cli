package com.huake.erp.risk.model.enums;

/**
 * CLI 风控计量判定原因（GGXM-7458）
 *
 * <p>以结果体字段返回，不占用 REST 错误码段：CLI 调用方（主服务 Agent 渠道）依据
 * {@code allowed} 与 {@code reason} 决定是否执行/返回业务数据，并向 CLI 输出明确提示。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public enum RiskCliReasonEnum {

    /**
     * 放行（含白名单、临时解锁窗口、模块未启用风控等豁免场景）。
     */
    PASS(true, "放行"),

    /**
     * 频率冷却：短时间请求过快，仅冷却 CLI 渠道，不锁定网页。
     */
    COOLDOWN(false, "操作过于频繁，已临时冷却"),

    /**
     * 已达日限额并命中锁定梯次，或账号/模块处于锁定中。
     */
    BLOCKED(false, "今日操作已达上限，操作被拦截"),

    /**
     * 列表/搜索当日返回的不同档案数达到配置上限，暂停返回新增名录。
     */
    LIST_LIMIT(false, "今日列表返回量已达上限"),

    /**
     * 调用参数不完整或计量类型非法，属于接入方缺陷，不应自动重试。
     */
    PARAM_INVALID(false, "风控计量参数不完整"),

    /**
     * 无法确认身份、锁定状态或额度（风控存储/服务异常）。CLI 敏感查询按 fail-closed 暂时拒绝。
     */
    RISK_UNAVAILABLE(false, "风控服务暂时不可用，请稍后重试");

    private final boolean allowed;
    private final String message;

    RiskCliReasonEnum(boolean allowed, String message) {
        this.allowed = allowed;
        this.message = message;
    }

    public boolean isAllowed() {
        return allowed;
    }

    public String getMessage() {
        return message;
    }
}
