package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 入库|出库检验结果
 *
 * @author heyangyang
 * @since 2023-03-16
 */
@Getter
@AllArgsConstructor
public enum WmsInspectionResultEnum {

    UN_INSPECTION(0, "未检验"),
    PART_QUALIFIED(1, "部分合格"),
    UN_QUALIFIED(2, "不合格"),
    ALL_QUALIFIED(3, "全部合格");


    private final Integer value;

    private final String desc;

}
