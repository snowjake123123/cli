package com.huake.erp.wms.migration.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ERP SKU 主数据迁移查询结果。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationMasterSkuRecord {

    private Long tenantId;
    private Long orgId;

    private Long skuPdId;
    private Long pdId;
    private String skuCode;
    private String pdCode;
    private String productName;
    private String productModel;
    private String specification;
    private String productSpecification;
    private String replenishSpecs;
    private Long meterUnitId;
    private String meterUnitNameCn;
    private String meterUnitNameEn;
    private String meterUnitSymbol;
    private String unitName;

    /**
     * 是否启用效期管理（来源主数据效期开关，SKU 级属性；与组织级批次管理参数无关）。
     */
    private Boolean expiryEnabled;
    private Long inventoryReferenceCount;
    private LocalDateTime sourceEffectiveAt;
}

