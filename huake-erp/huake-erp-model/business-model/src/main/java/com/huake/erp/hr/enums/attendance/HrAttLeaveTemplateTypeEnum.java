package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

/**
 * 假期模板类型。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttLeaveTemplateTypeEnum {
    NORMAL(1, "普通假"),
    ANNUAL(2, "年假"),
    MATERNITY(3, "产假"),
    PRENATAL(4, "产检假"),
    COMPENSATORY(5, "调休假");

    private final Integer code;
    private final String name;

    /**
     * 只能有一条启用假期类型集合。
     */
    public static Set<Integer> getLimitOneTypeSet() {
        return Set.of(ANNUAL.getCode(), MATERNITY.getCode(), PRENATAL.getCode(), COMPENSATORY.getCode());
    }

    /**
     * 有余额的假期类型集合。
     */
    public static Set<Integer> getHasBanlanceTypeSet() {
        return Set.of(ANNUAL.getCode(), COMPENSATORY.getCode());
    }

    /**
     * 按编码取枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttLeaveTemplateTypeEnum getByCode(Integer code) {
        for (HrAttLeaveTemplateTypeEnum e : values()) {
            if (e.getCode().equals(code)) {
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
        HrAttLeaveTemplateTypeEnum e = getByCode(code);
        return e == null ? null : e.getName();
    }

}
