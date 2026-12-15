package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 排序类型枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-28
 */
@Getter
@AllArgsConstructor
public enum SortTypeEnum {

    /**
     * 降序
     */
    DESC(0, "DESC"),
    /**
     * 升序
     */
    ASC(1, "ASC");

    private final Integer code;

    private final String desc;

    /**
     * 匹配不到默认返回降序
     *
     * @param code 升降序标识
     * @return 升序 or 降序
     */
    public static String getDescByCode(Integer code) {
        for (SortTypeEnum sortTypeEnum : SortTypeEnum.values()) {
            if (sortTypeEnum.getCode().equals(code)) {
                return sortTypeEnum.getDesc();
            }
        }
        return null;
    }

}
