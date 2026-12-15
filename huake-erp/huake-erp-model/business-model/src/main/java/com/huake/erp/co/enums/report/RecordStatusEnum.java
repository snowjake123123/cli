package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告状态枚举（co_wr_record.status）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum RecordStatusEnum {

    /**
     * 草稿（仅汇报人可见）
     */
    DRAFT(1, "草稿"),

    /**
     * 已提交
     */
    SUBMITTED(2, "已提交"),

    /**
     * 已审阅
     */
    REVIEWED(3, "已审阅"),

    /**
     * 退回修改
     */
    RETURNED(4, "退回修改"),

    /**
     * 已归档
     */
    ARCHIVED(5, "已归档");

    /**
     * 状态编码
     */
    private final Integer code;

    /**
     * 状态名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 状态编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static RecordStatusEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (RecordStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
