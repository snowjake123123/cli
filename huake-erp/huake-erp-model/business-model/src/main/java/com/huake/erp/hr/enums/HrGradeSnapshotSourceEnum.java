package com.huake.erp.hr.enums;

import lombok.Getter;

/**
 * 快照来源枚举（通用标准/岗位标准）
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
public enum HrGradeSnapshotSourceEnum {

    UNIVERSAL(1, "通用标准"),
    POST(2, "岗位标准");

    private final Integer val;
    private final String desc;

    HrGradeSnapshotSourceEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }
}
