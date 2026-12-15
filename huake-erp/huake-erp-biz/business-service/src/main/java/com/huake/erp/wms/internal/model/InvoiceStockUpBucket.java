package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.entity.WmsInvoiceProductSku;

import java.math.BigDecimal;

/**
 * 出运SKU上同一备货方式的有量桶。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
public class InvoiceStockUpBucket {

    /**
     * 备货方式，取值见 {@link com.huake.erp.business.enums.BizPdStockUpEnum}。
     */
    private final Integer stockUpType;
    /**
     * 计划发货数量合计。
     */
    private BigDecimal plannedQty = BigDecimal.ZERO;
    /**
     * 工厂直发数量合计。
     */
    private BigDecimal directQty = BigDecimal.ZERO;
    /**
     * 非工厂直发数量合计。
     */
    private BigDecimal nonDirectQty = BigDecimal.ZERO;

    /**
     * 按备货方式新建空桶。
     *
     * @param stockUpType 备货方式
     */
    public InvoiceStockUpBucket(Integer stockUpType) {
        this.stockUpType = stockUpType;
    }

    /**
     * 累加同一备货方式下的出运数量。
     *
     * @param sku 出运SKU
     */
    public void add(WmsInvoiceProductSku sku) {
        add(sku.getSkuPlannedShipmentCount(), sku.getDirectDeliveryNum(), sku.getNonDirectDeliveryNum());
    }

    /**
     * 按已拆出的精确备货桶累加数量。
     *
     * @param planned 计划发货数量
     * @param direct 工厂直发数量
     * @param nonDirect 非工厂直发数量
     */
    public void add(BigDecimal planned, BigDecimal direct, BigDecimal nonDirect) {
        plannedQty = plannedQty.add(nullToZero(planned));
        directQty = directQty.add(nullToZero(direct));
        nonDirectQty = nonDirectQty.add(nullToZero(nonDirect));
    }

    /**
     * 备货方式。
     *
     * @return 备货方式
     */
    public Integer stockUpType() {
        return stockUpType;
    }

    /**
     * 计划发货数量。
     *
     * @return 计划发货数量
     */
    public BigDecimal plannedQty() {
        return plannedQty;
    }

    /**
     * 工厂直发数量。
     *
     * @return 工厂直发数量
     */
    public BigDecimal directQty() {
        return directQty;
    }

    /**
     * 非工厂直发数量。
     *
     * @return 非工厂直发数量
     */
    public BigDecimal nonDirectQty() {
        return nonDirectQty;
    }

    private BigDecimal nullToZero(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity;
    }
}
