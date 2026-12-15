package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤操作日志动作枚举。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttLogActionEnum {
    /** 新增 */
    ADD(1, "新增"),
    /** 修改 */
    UPDATE(2, "修改"),
    /** 删除 */
    DELETE(3, "删除"),
    /** 启用 */
    ENABLE(4, "启用"),
    /** 停用 */
    DISABLE(5, "停用"),
    /** 解绑 */
    UNBIND(6, "解绑");

    private final Integer code;
    private final String name;

    /**
     * 按编码解析枚举。
     *
     * @param code 编码
     * @return 枚举，未匹配返回 null
     */
    public static HrAttLogActionEnum fromValue(Integer code) {
        for (HrAttLogActionEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}
