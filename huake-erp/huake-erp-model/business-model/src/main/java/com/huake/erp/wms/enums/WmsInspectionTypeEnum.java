package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 出库、入库 检验方式
 *
 * @author xiaokang
 * @since 2023-04-04
 */
@Getter
@AllArgsConstructor
public enum WmsInspectionTypeEnum {

    ALL_INSPECTION(0, "全检"),
    PART_INSPECTION(1, "抽检"),
    FREE_INSPECTION(2, "免检");

    private final Integer value;

    private final String desc;

}
