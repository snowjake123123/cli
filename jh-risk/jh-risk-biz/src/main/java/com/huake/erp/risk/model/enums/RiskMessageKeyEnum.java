package com.huake.erp.risk.model.enums;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数据泄露风控通知消息 Key 枚举（独立服务自包含，冗余存储，不依赖共享枚举）
 * <p>msgKey 与 {@code MessageKeyEnum} 中的 RISK_BROWSE_*_MSG 保持一致，用于对接主服务站内信/邮件推送。</p>
 *
 * @since 2026-08-28
 */
@Getter
@AllArgsConstructor
public enum RiskMessageKeyEnum {
    // 数据泄露风控-数据浏览量预警提醒
    RISK_BROWSE_WARN_MSG("RISK_BROWSE_WARN_MSG", "数据浏览量预警提醒", false, BizSourceBillTypeEnum.NONE),
    // 数据泄露风控-数据浏览量拦截提醒
    RISK_BROWSE_BLOCK_MSG("RISK_BROWSE_BLOCK_MSG", "数据浏览量拦截提醒", false, BizSourceBillTypeEnum.NONE),
    // 数据泄露风控-数据浏览量解锁提醒
    RISK_BROWSE_UNLOCK_MSG("RISK_BROWSE_UNLOCK_MSG", "数据浏览量解锁提醒", false, BizSourceBillTypeEnum.NONE);

    /**
     * 消息类型
     */
    private final String msgKey;
    /**
     * 消息标题
     */
    private final String msgTitle;
    /**
     * 是否跳转
     */
    private final Boolean isJump;
    /**
     * 单据枚举
     */
    private final BizSourceBillTypeEnum billTypeEnum;
}