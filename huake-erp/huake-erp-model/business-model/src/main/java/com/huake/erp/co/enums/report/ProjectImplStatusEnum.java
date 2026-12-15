package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 项目方案实施状态枚举（co_wr_project.impl_status）
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Getter
@AllArgsConstructor
public enum ProjectImplStatusEnum {

    /**
     * 未开始
     */
    NOT_START(1, "未开始"),

    /**
     * 进行中
     */
    IN_PROGRESS(2, "进行中"),

    /**
     * 已完成
     */
    COMPLETED(3, "已完成"),

    /**
     * 已终止
     */
    TERMINATED(4, "已终止");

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
    public static ProjectImplStatusEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ProjectImplStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
