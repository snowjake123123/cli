package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告子类型枚举（co_wr_record.report_type / co_wr_rule.report_type / co_wr_template.report_type）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum ReportTypeEnum {

    /**
     * 日报
     */
    DAILY(1, "日报", 1),

    /**
     * 周报
     */
    WEEKLY(2, "周报", 1),

    /**
     * 月报
     */
    MONTHLY(3, "月报", 1),

    /**
     * 季度复盘
     */
    QUARTER(4, "季度复盘", 2),

    /**
     * 年度述职
     */
    ANNUAL(5, "年度述职", 3),

    /**
     * 项目方案
     */
    PROJECT_PLAN(6, "项目方案", 4);

    /**
     * 子类型编码
     */
    private final Integer code;

    /**
     * 子类型名称
     */
    private final String desc;

    /**
     * 所属业务大类编码（对应 RecordTypeEnum.code）
     */
    private final Integer recordType;

    /**
     * 按编码解析枚举
     *
     * @param code 子类型编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static ReportTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ReportTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
