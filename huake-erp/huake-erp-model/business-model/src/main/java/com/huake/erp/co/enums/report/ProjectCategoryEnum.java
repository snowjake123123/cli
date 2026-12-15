package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 项目方案分类枚举（co_wr_project.category）
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Getter
@AllArgsConstructor
public enum ProjectCategoryEnum {

    /**
     * 流程优化
     */
    PROCESS_OPTIMIZE(1, "流程优化"),

    /**
     * 产品规划
     */
    PRODUCT_PLAN(2, "产品规划"),

    /**
     * 经营改善
     */
    BUSINESS_IMPROVE(3, "经营改善"),

    /**
     * 其他方案
     */
    OTHER(4, "其他方案");

    /**
     * 分类编码
     */
    private final Integer code;

    /**
     * 分类名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 分类编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static ProjectCategoryEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ProjectCategoryEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
