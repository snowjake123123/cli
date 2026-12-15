package com.huake.erp.hr.service.attendance.internal;

import lombok.Getter;

/**
 * 保留考勤导入字段校验的失败编码及来源值，供行结果和异常报告使用。
 *
 * @author lwk
 * @since 2026-11-06
 */
@Getter
public final class HrAttImportFieldException extends IllegalArgumentException {
    /**
     * PRD定义的行级失败编码。
     */
    private final String resultCode;
    /**
     * 出错字段的来源列名。
     */
    private final String field;
    /**
     * 原始单元格值，不由标准化值反推。
     */
    private final String rawValue;

    /**
     * 创建可定位来源字段的校验异常。
     *
     * @param resultCode 行级失败编码
     * @param field 来源列名
     * @param rawValue 原始单元格值
     */
    public HrAttImportFieldException(String resultCode, String field, String rawValue) {
        super(resultCode + ": " + field + "=" + rawValue);
        this.resultCode = resultCode;
        this.field = field;
        this.rawValue = rawValue;
    }
}
