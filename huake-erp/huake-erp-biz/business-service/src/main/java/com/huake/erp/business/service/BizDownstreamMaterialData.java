package com.huake.erp.business.service;

import com.huake.erp.business.entity.BizProductionMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOrderMaterial;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 下游生成使用的辅料数据。
 *
 * @author sunxk
 * @since 2026-08-25
 */
@Getter
public class BizDownstreamMaterialData {

    private final Long skuPdId;
    private final Long bomId;
    private final BigDecimal suggested;
    private final Integer supplierType;
    private final Integer convertSupplierType;
    private final Object entity;

    @Setter
    private BigDecimal stock;
    @Setter
    private Long supplierId;
    @Setter
    private PdSkuPageVo sku;

    /**
     * 包装生产订单辅料。
     *
     * @param entity 生产订单辅料
     */
    public BizDownstreamMaterialData(BizProductionMaterial entity) {
        this.entity = entity;
        this.skuPdId = entity.getSkuPdId();
        this.bomId = entity.getBomId();
        this.suggested = entity.getSuggestedMaterialQuantity();
        this.supplierType = entity.getSupplierType();
        this.convertSupplierType = entity.convertSupplierType();
        this.supplierId = entity.getSupplierId();
    }

    /**
     * 包装委外订单辅料。
     *
     * @param entity 委外订单辅料
     */
    public BizDownstreamMaterialData(PmOutsourcingOrderMaterial entity) {
        this.entity = entity;
        this.skuPdId = entity.getSkuPdId();
        this.bomId = entity.getBomId();
        this.suggested = entity.getSuggestedMaterialQuantity();
        this.supplierType = entity.getSupplierType();
        this.convertSupplierType = entity.convertSupplierType();
        this.supplierId = entity.getSupplierId();
    }
}
