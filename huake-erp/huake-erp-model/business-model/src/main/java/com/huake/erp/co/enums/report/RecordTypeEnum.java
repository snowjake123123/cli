package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告业务大类枚举（co_wr_record.record_type）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum RecordTypeEnum {

    /**
     * 工作报告（日报/周报/月报）
     */
    WORK_REPORT(1, "工作报告"),

    /**
     * 季度复盘
     */
    QUARTER_REVIEW(2, "季度复盘"),

    /**
     * 年度述职
     */
    ANNUAL_REPORT(3, "年度述职"),

    /**
     * 项目方案
     */
    PROJECT_PLAN(4, "项目方案");

    /**
     * 业务大类编码
     */
    private final Integer code;

    /**
     * 业务大类名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 业务大类编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static RecordTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (RecordTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
