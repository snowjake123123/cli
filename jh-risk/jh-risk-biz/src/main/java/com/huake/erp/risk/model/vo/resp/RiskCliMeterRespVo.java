package com.huake.erp.risk.model.vo.resp;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * CLI 风控计量结果（GGXM-7458）
 *
 * <p>HTTP 状态统一为 200，由 {@link #allowed} 与 {@link #reason} 表达判定，避免调用方把
 * 风控拒绝误判为系统异常而自动重试。调用方对超时、非 200 或无法解析的响应按 fail-closed 处理。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Data
@Accessors(chain = true)
public class RiskCliMeterRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 是否允许继续执行业务查询/返回数据。
     */
    private Boolean allowed;

    /**
     * 判定原因码，见 {@code RiskCliReasonEnum}：PASS/COOLDOWN/BLOCKED/LIST_LIMIT/PARAM_INVALID/RISK_UNAVAILABLE。
     */
    private String reason;

    /**
     * 面向 CLI 用户的中文提示（不包含原始敏感数据）。
     */
    private String message;

    /**
     * 是否属于未启用风控的模块（仅 DETAIL/LIST 可能返回）。
     */
    private Boolean monitored;

    private Long moduleId;

    private String moduleName;

    /**
     * 当前业务日已计量数量（详情为不同档案数，列表为不同返回档案数，频率为窗口内请求加权数）。
     */
    private Long count;

    /**
     * 当前生效限额；未启用时为空或 0。
     */
    private Long limit;

    /**
     * 剩余额度。
     */
    private Long remain;

    /**
     * 频率冷却剩余秒数（reason=COOLDOWN 时返回），CLI 应停止自动重试并在该时间后再试。
     */
    private Long retryAfterSeconds;

    /**
     * 锁定截止时间（reason=BLOCKED 时返回）。
     */
    private Date lockUntil;

    /**
     * 管理员临时放行截止时间（白名单/解锁窗口豁免时返回）。
     */
    private Date unlockUntil;

    /**
     * 是否命中白名单豁免。
     */
    private Boolean whitelisted;

    /**
     * 是否处于临时解锁窗口。
     */
    private Boolean unlocked;

    /**
     * 关联风控事件ID（日限额锁定时返回），便于审计排查。
     */
    private Long eventId;

    /**
     * 风控服务端时间，避免依赖 CLI 本地时钟计算冷却/解锁。
     */
    private Date serverTime;

    public static RiskCliMeterRespVo pass(String reason, String message, Date now) {
        return new RiskCliMeterRespVo()
                .setAllowed(Boolean.TRUE)
                .setMonitored(Boolean.TRUE)
                .setReason(reason)
                .setMessage(message)
                .setServerTime(now);
    }

    public static RiskCliMeterRespVo deny(String reason, String message, Date now) {
        return new RiskCliMeterRespVo()
                .setAllowed(Boolean.FALSE)
                .setMonitored(Boolean.TRUE)
                .setReason(reason)
                .setMessage(message)
                .setServerTime(now);
    }
}
