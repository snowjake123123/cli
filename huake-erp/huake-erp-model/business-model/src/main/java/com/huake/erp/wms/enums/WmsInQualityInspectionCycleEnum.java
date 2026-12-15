package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 入库检验类型
 *
 * @author heyangyang
 * @since 2023-03-16
 */
@Getter
@AllArgsConstructor
public enum WmsInQualityInspectionCycleEnum {

    FIRST_INSPECTION(0, "初检"),
    RE_INSPECTION(1, "复检");


    private final Integer value;

    private final String desc;

}
