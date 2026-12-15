package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 拜访地点校验结果枚举。
 *
 * <p>PRD §3.5（08-28 裁决）：三值，符合/偏差/不适用；签到时立即计算并固化，签退不重算。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttLocationResultEnum {

    /** 选中带有效地点的申请拜访行且签到位置在允许范围内 */
    MATCH(1, "符合"),
    /** 签到位置超出申请拜访行允许范围 */
    DEVIATION(2, "偏差"),
    /** 未关联外出申请、申请无拜访行或选择未绑定申请拜访行的通用对象（不构成异常） */
    NOT_APPLICABLE(3, "不适用");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttLocationResultEnum fromValue(Integer code) {
        if (code == null) {
            return null;
        }
        for (HrAttLocationResultEnum e : values()) {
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
        HrAttLocationResultEnum e = fromValue(code);
        return e == null ? null : e.getName();
    }
}
