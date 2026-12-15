package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author huixiao.song
 * @date 2024-10-14
 * @desc
 */
@Getter
@AllArgsConstructor
public enum SalesOrderProductTypeEnum {

    STANDARD(0, "标准品", "SalesOrderProductTypeEnum.STANDARD"),

    GIFT(1, "赠品", "SalesOrderProductTypeEnum.GIFT");

    private final Integer code;

    private final String value;

    private final String i18nKey;
}
