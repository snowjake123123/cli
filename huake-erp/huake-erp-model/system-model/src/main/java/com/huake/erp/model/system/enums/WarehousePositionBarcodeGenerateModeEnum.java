package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 仓库仓位位置条码生成方式。
 *
 * @author 杨海生
 * @since 2026-08-14
 */
@Getter
@AllArgsConstructor
public enum WarehousePositionBarcodeGenerateModeEnum {

    /** 历史补齐 */
    BACKFILL(1),

    /** 新增自动生成 */
    AUTO_CREATE(2);

    private final int value;
}
