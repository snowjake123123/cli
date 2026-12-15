package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作签到状态枚举。
 *
 * <p>PRD §1.2：单一状态字段，签到中/正常/异常，不拆生命周期或异常第二状态。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttSignInStatusEnum {

    /** 签到成功且尚未签退，且仍在允许签退窗口内 */
    SIGNING(1, "签到中"),
    /** 已完成签到和签退，未命中任何固定异常原因 */
    NORMAL(2, "正常"),
    /** 已完成但命中固定异常原因之一或多项，或到达签退截止时间仍未签退 */
    ABNORMAL(3, "异常");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttSignInStatusEnum fromValue(Integer code) {
        if (code == null) {
            return null;
        }
        for (HrAttSignInStatusEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 按编码取名称。
     *
     * @param code 编码
     * @return 名称，未匹配返回 null
     */
    public static String getNameByCode(Integer code) {
        HrAttSignInStatusEnum e = fromValue(code);
        return e == null ? null : e.getName();
    }
}
