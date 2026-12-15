package com.huake.erp.wms.migration.model;

import com.huake.erp.common.tools.util.JHLongUtil;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 历史库存迁移主数据自动修复候选。
 *
 * @author kimi0614
 * @since 2026-08-27
 */
@Getter
@Setter
public class MigrationMasterDataRepairCandidate {

    /**
     * 来源租户 ID。
     */
    private Long tenantId;
    /**
     * 来源组织 ID。
     */
    private Long orgId;
    /**
     * 历史 SKU 产品 ID，补建时必须原值保留。
     */
    private Long skuPdId;
    /**
     * 关联产品 ID。
     */
    private Long pdId;
    /**
     * SKU 编码。
     */
    private String skuCode;
    /**
     * 产品编码。
     */
    private String pdCode;
    /**
     * 产品名称。
     */
    private String productName;
    /**
     * 产品型号。
     */
    private String productModel;
    /**
     * 产品规格。
     */
    private String specification;
    /**
     * SKU 名称。
     */
    private String skuName;
    /**
     * SKU 补充规格。
     */
    private String replenishSpecs;
    /**
     * 计量单位 ID。
     */
    private Long meterUnitId;
    /**
     * 中文计量单位名称。
     */
    private String meterUnitNameCn;
    /**
     * 英文计量单位名称。
     */
    private String meterUnitNameEn;
    /**
     * 计量单位符号。
     */
    private String meterUnitSymbol;
    /**
     * 供应商 ID。
     */
    private Long supplierId;
    /**
     * 供应商名称。
     */
    private String supplierName;
    /**
     * 供应商类型。
     */
    private Integer supplierType;
    /**
     * 供货等级。
     */
    private Integer supplyGrade;
    /**
     * 厂家货号。
     */
    private String manufacturerNo;
    /**
     * 生产周期。
     */
    private String productionCycle;
    /**
     * 是否启用效期管理。
     */
    private Integer expiryEnabled;
    /**
     * SKU 状态。
     */
    private Integer skuStatus;
    /**
     * 去重后的历史证据数量。
     */
    private Long evidenceCount;
    /**
     * 证据推导出的产品 ID。
     */
    private Long evidencePdId;
    /**
     * 同 SKU 引用的产品数量。
     */
    private Long referencePdCount;
    /**
     * 同租户下引用该 SKU 的组织数量。
     */
    private Long referenceScopeCount;
    /**
     * 所有历史引用是否指向同一产品且产品 ID 非空。
     */
    private Boolean referenceConsistent;
    /**
     * SKU 在当前租户组织下是否可安全使用。
     */
    private Boolean skuScopeConsistent;
    /**
     * SKU 身份必填字段是否完整；计量单位缺失不影响主数据闭合。
     */
    private Boolean skuDataComplete;
    /**
     * 当前租户组织是否已经存在 SKU 行。
     */
    private Boolean skuExists;
    /**
     * 相同 SKU 主键是否已存在于其他租户或组织，存在时不可保留原主键补建。
     */
    private Boolean skuIdConflict;
    /**
     * 产品库存设置是否存在。
     */
    private Boolean inventoryExists;
    /**
     * 已有库存设置 ID。
     */
    private Long inventoryId;
    /**
     * 默认仓库 ID。
     */
    private Long defaultWarehouseId;
    /**
     * 入库检验方式。
     */
    private Integer inboundInspectionType;
    /**
     * 入库检验比例，单位百分比。
     */
    private BigDecimal inboundInspectionRatio;
    /**
     * 出库检验方式。
     */
    private Integer outboundInspectionType;
    /**
     * 出库检验比例，单位百分比。
     */
    private BigDecimal outboundInspectionRatio;
    /**
     * 出库检验天数。
     */
    private Integer outboundInspectionDays;
    /**
     * 保质期天数。
     */
    private Integer shelfLifeDays;
    /**
     * 保质期单位。
     */
    private String sellDateUnit;

    /**
     * 判断候选是否具备自动修复所需的唯一身份和必填字段。
     *
     * @return 是否可以自动修复
     */
    public boolean isAutoRepairable() {
        boolean existingSkuClosed = Boolean.TRUE.equals(skuExists)
                && referencePdCount != null && referencePdCount == 1
                && referenceScopeCount != null && referenceScopeCount == 1
                && Boolean.TRUE.equals(referenceConsistent)
                && Boolean.TRUE.equals(skuScopeConsistent)
                && Boolean.TRUE.equals(skuDataComplete);
        boolean recoverableSkuClosed = !Boolean.TRUE.equals(skuExists)
                && evidenceCount != null && evidenceCount == 1
                && Objects.equals(evidencePdId, pdId)
                && Boolean.TRUE.equals(skuScopeConsistent)
                && referenceScopeCount != null && referenceScopeCount == 1
                && !Boolean.TRUE.equals(skuIdConflict);
        return JHLongUtil.isNotNullOrZero(tenantId) && JHLongUtil.isNotNullOrZero(orgId)
                && JHLongUtil.isNotNullOrZero(skuPdId) && JHLongUtil.isNotNullOrZero(pdId) && hasText(skuCode)
                && Boolean.TRUE.equals(referenceConsistent)
                && (existingSkuClosed || recoverableSkuClosed);
    }

    /**
     * 判断是否仍需要 ERP 本地补建。
     *
     * @return SKU 或库存设置是否缺失
     */
    public boolean needsRepair() {
        return !JHLongUtil.isNotNullOrZero(tenantId) || !JHLongUtil.isNotNullOrZero(orgId)
                || !Boolean.TRUE.equals(skuExists)
                || !Boolean.TRUE.equals(inventoryExists)
                || referenceScopeCount == null || referenceScopeCount != 1
                || !Boolean.TRUE.equals(skuScopeConsistent)
                || !Boolean.TRUE.equals(skuDataComplete)
                || !Boolean.TRUE.equals(referenceConsistent);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
