package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 拣配包装单 检验状态枚举
 *
 * @author jiangzc
 * @since 2023-05-04
 */
@Getter
@AllArgsConstructor
public enum WmsCheckStatusEnum {

    SKIP_INSPECTION(0, "跳过检验"),
    EXEMPT_INSPECTION(1, "免检"),
    UN_INSPECTION(2, "未检验"),
    SUBMITTED_INSPECTION(3, "已送检"),
    VERIFIED(4, "已检验");


    private final Integer value;

    private final String desc;
}
