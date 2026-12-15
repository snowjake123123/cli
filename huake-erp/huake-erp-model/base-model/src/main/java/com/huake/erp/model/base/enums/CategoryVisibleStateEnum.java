package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 分类可见状态枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-24
 */
@Getter
@AllArgsConstructor
public enum CategoryVisibleStateEnum {

    /**
     * 未分组可见程度
     */
    COMPLETELY_INVISIBLE(0, "完全不可见"),
    PARTIALLY_INVISIBLE(1, "部分不可见"),
    OTHER_CONDITIONS(2, "其他情况"),
    PD_IMG_ALBUM(3, "产品图库"),
    PD_HANDBOOK(4, "产品手册");

    private final Integer code;

    private final String desc;

}
