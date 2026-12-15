package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作签到跟进联系方向枚举，对齐客户联系记录 bp_contact_record.is_into。
 *
 * <p>注意：编码语义与改造前的 HrAttFollowUpDirectionEnum 相反。
 * 原签到侧为 1出2入，客户联系记录为 1进2出，本次对齐基准故取后者。
 * PRD-考勤管理-工作签到-APP-v2.10.md:112 只规定「前四类默认联系方向『出』」，
 * 未规定数字编码，故反转不违反 PRD。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttIsIntoEnum {

    /** 进：从对象方到我方，默认值 */
    IN(1, "进"),
    /** 出：从我方出发到对象方 */
    OUT(2, "出");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttIsIntoEnum fromValue(Integer code) {
        if (code == null) {
            return null;
        }
        for (HrAttIsIntoEnum e : values()) {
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
        HrAttIsIntoEnum e = fromValue(code);
        return e == null ? null : e.getName();
    }
}