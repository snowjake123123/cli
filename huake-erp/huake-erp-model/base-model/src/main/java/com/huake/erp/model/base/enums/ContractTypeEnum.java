package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 合同类型枚举
 */
@Getter
@AllArgsConstructor
public enum ContractTypeEnum {

    ADMINISTRATIVE(1, "行政合同"),
    BUSINESS(2, "业务合同"),
    COMMERCIAL(3, "商务合同");

    private final Integer value;
    private final String desc;
}
