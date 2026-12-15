package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 行政考勤节点结果。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@AllArgsConstructor
public enum HrAttNodeResultEnum {

    NORMAL(1, "正常"),
    LATE(2, "迟到"),
    SEVERE_LATE(3, "严重迟到"),
    ABSENT_LATE(4, "旷工迟到"),
    EARLY(5, "早退"),
    MISSING(6, "缺卡");

    private final Integer code;

    private final String name;

    /**
     * 读取现行节点结果，历史免卡编码按空结果处理。
     *
     * @param code 节点结果编码
     * @return 有效结果编码，或空
     */
    public static Integer normalize(Integer code) {
        return code != null && code >= NORMAL.code && code <= MISSING.code ? code : null;
    }
}
