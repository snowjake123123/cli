package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 操作日志对象类型枚举（co_wr_operation_log.object_type）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum LogObjectTypeEnum {

    /**
     * 规则
     */
    RULE(1, "规则"),

    /**
     * 模板
     */
    TEMPLATE(2, "模板"),

    /**
     * 报告
     */
    RECORD(3, "报告");

    /**
     * 对象类型编码
     */
    private final Integer code;

    /**
     * 对象类型名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 对象类型编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static LogObjectTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (LogObjectTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
