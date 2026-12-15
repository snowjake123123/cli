package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ERP 仓库主数据迁移查询结果。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationMasterWarehouseRecord {

    private Long tenantId;

    private Long warehouseId;
    private Long orgId;
    private String warehouseCode;
    private String warehouseName;
    private String warehouseBarcode;
    private Boolean positionEnabled;
    private Integer warehouseType;
    private Integer status;
    private Boolean deleted;
    private LocalDateTime sourceEffectiveAt;
}
