package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 预警方式：1-库存百分比预警，2-库存阈值预警枚举
 *
 * @author lwk
 * @since 2026-01-19
 */
@Getter
@AllArgsConstructor
public enum WmsInvWarningModeEnum {

    PERCENTAGE(1, "库存百分比预警"),
    THRESHOLD(2, "库存阈值预警");

    private final Integer value;
    private final String desc;


}
