package com.huake.erp.log.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 字段变更操作类型枚举
 *
 * @author xiaokang
 * @since 2026-01-14
 */
@Getter
@AllArgsConstructor
public enum FieldChangeActionType {

    /**
     * 修改
     */
    UPDATE("UPDATE", "修改", "Modified"),

    /**
     * 新增
     */
    CREATE("CREATE", "新增", "Created"),

    /**
     * 删除
     */
    DELETE("DELETE", "删除", "Deleted"),

    /**
     * 提交
     */
    SUBMIT("SUBMIT", "提交", "Submitted"),

    /**
     * 审核
     */
    APPROVE("APPROVE", "审核", "Approved"),

    /**
     * 作废
     */
    CANCEL("CANCEL", "作废", "Cancelled"),

    /**
     * 导入
     */
    IMPORT("IMPORT", "导入", "import");

    /**
     * 操作类型代码
     */
    private final String code;

    /**
     * 中文描述
     */
    private final String descriptionZh;

    /**
     * 英文描述
     */
    private final String descriptionEn;

    /**
     * 根据代码获取枚举
     */
    public static FieldChangeActionType fromCode(String code) {
        for (FieldChangeActionType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return UPDATE; // 默认返回修改
    }
}
