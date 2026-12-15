package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统内置 基础数据 key代表数据库id
 *
 * @author xiaokang
 * @since 2023-06-16
 */
@Getter
@AllArgsConstructor
public enum SysBuildInBaseDataEnum {
    WMS_SETTLEMENT_COST(1669542326105354241L, "物流结算费用"),
    WMS_EXPRESS_TRANS_COST(1641363825717624833L, "快递运输费");

    private final Long key;
    private final String value;


}
