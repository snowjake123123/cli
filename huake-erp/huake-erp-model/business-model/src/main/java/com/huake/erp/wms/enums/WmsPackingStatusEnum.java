package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 拣配包装单打包状态枚举
 *
 * @author jiangzc
 * @since 2023-05-04
 */
@Getter
@AllArgsConstructor
public enum WmsPackingStatusEnum {

    UN_PACKING(0, "未打包"),
    PART_PACKING(1, "部分打包"),
    ALL_PACKING(2, "已打包");


    private final Integer value;

    private final String desc;
}
