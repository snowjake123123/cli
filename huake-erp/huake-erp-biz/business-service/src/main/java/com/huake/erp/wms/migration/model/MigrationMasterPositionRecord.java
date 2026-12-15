package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ERP 仓位主数据迁移查询结果。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationMasterPositionRecord {

    private Long tenantId;
    private Long orgId;

    /**
     * 仓位 ID。
     */
    private Long positionId;

    /**
     * 所属仓库 ID。
     */
    private Long warehouseId;

    /**
     * 仓库编码。
     */
    private String warehouseCode;

    /**
     * 仓库名称。
     */
    private String warehouseName;

    /**
     * 仓库类型。
     */
    private Integer warehouseType;

    /**
     * 仓位编码。
     */
    private String positionCode;

    /**
     * 仓位位置条码。
     */
    private String positionBarcode;

    /**
     * 库区编码。
     */
    private String areaCode;

    /**
     * 货架编码。
     */
    private String shelfCode;

    /**
     * 仓位状态。
     */
    private Integer status;

    /**
     * 来源生效时间。
     */
    private LocalDateTime sourceEffectiveAt;
}
