package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告版本状态枚举（co_wr_record_version.version_status）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum VersionStatusEnum {

    /**
     * 已提交
     */
    SUBMITTED(2, "已提交"),

    /**
     * 已撤回（历史标记）
     */
    WITHDRAWN(3, "已撤回"),

    /**
     * 已退回（历史标记）
     */
    RETURNED(4, "已退回"),

    /**
     * 已归档
     */
    ARCHIVED(5, "已归档");

    /**
     * 版本状态编码
     */
    private final Integer code;

    /**
     * 版本状态名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 版本状态编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static VersionStatusEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (VersionStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
