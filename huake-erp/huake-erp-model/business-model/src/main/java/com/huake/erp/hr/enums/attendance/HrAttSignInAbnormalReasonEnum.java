package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作签到异常原因枚举。
 *
 * <p>PRD §3.5 / TDD-05 §3.2：异常原因固定四项枚举（拜访地点偏差、签到与签退位置偏差、持续时长过短、未签退），
 * 同一记录可命中多项，存库时按 {@link #getName()} 拼接逗号分隔；不扩展、不提供兜底值、不出现「未签退超时」。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttSignInAbnormalReasonEnum {

    /** 签到位置与外出申请拜访行位置偏差超出设置阈值 */
    LOCATION_DEVIATION(1, "拜访地点偏差"),
    /** 签到位置与签退位置偏差超出设置阈值 */
    SIGN_IN_OUT_DEVIATION(2, "签到与签退位置偏差"),
    /** 签退成功但持续时长短于设置阈值 */
    DURATION_TOO_SHORT(3, "持续时长过短"),
    /** 到达签退截止时间仍未签退（由过期补偿任务或入口关闭触发） */
    NOT_SIGNED_OUT(4, "未签退");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttSignInAbnormalReasonEnum fromValue(Integer code) {
        if (code == null) {
            return null;
        }
        for (HrAttSignInAbnormalReasonEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 按枚举名称解析（与存库值一致，用于拆解异常原因字符串）。
     *
     * @param name 名称
     * @return 枚举，未匹配返回 null
     */
    public static HrAttSignInAbnormalReasonEnum fromName(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        for (HrAttSignInAbnormalReasonEnum e : values()) {
            if (e.name.equals(name)) {
                return e;
            }
        }
        return null;
    }
}