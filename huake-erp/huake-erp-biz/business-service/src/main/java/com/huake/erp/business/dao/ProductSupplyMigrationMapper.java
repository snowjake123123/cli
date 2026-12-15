package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanProductTempVo;
import com.huake.erp.business.vo.resp.BizSupplierProductInvoiceVo;
import com.huake.erp.business.vo.resp.BizSupplierProductMigrationQuantityVo;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.vo.resp.WmsInvoiceProductMigrationVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author heyangyang
 * @version 1.0
 * @since 2026-04-21
 */
@Mapper
public interface ProductSupplyMigrationMapper {


    /**
     * 获取所有供货计划单信息
     *
     * @param orgId 组织Id
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplyPlanBase> selectSupplyPlanBaseByOrgId(Long orgId);

    /**
     * 获取所有供货计划单产品信息
     *
     * @param orgId 组织Id
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplyPlanProductTempVo> selectSupplyPlanProductByOrgId(@Param("orgId") Long orgId);

    /**
     * 获取所有销售订单的入库数量信息
     *
     * @param orderIdList 订单Id列表
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplierProductMigrationQuantityVo> selectReceiptQuantityByOrderIdList(@Param("orderIdList") List<Long> orderIdList);

    /**
     * 获取所有销售订单的出库数量信息
     *
     * @param orderIdList 订单Id列表
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplierProductMigrationQuantityVo> selectOutboundQuantityByOrderIdList(@Param("orderIdList") List<Long> orderIdList);

    /**
     * 获取所有销售订单的出库数量信息
     *
     * @param orgId 组织id
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvoiceBase> selectWmsInvoiceByOrgId(@Param("orgId") Long orgId);

    /**
     * 获取所有销售订单的出库数量信息
     *
     * @param wmsInvoiceIdList 订单Id列表
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvoiceProductMigrationVo> selectWmsInvoiceProductByInvoiceIdList(@Param("wmsInvoiceIdList") List<Long> wmsInvoiceIdList);

    /**
     * 获取所有销售订单的出库数量信息
     *
     * @param parentIdList 订单Id列表
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvoiceProductMigrationVo> selectWmsInvoiceProductByInvoiceParentIdList(@Param("parentIdList") List<Long> parentIdList);

    /**
     * 获取所有销售订单的绑定数量信息
     *
     * @param saleIdList        销售订单Id列表
     * @param ibdRelationIdList
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplierProductMigrationQuantityVo> selectIbdQuantityByOrderIdList(@Param("saleIdList") List<Long> saleIdList, @Param("ibdRelationIdList") List<Long> ibdRelationIdList);

    /**
     * 获取所有销售订单的绑定数量信息
     *
     * @param saleIdList 销售订单Id列表
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplierProductInvoiceVo> selectSupplyPlanProductBySaleIds(@Param("saleIdList") List<Long> saleIdList);

    /**
     * 获取所有销售订单的绑定数量信息
     *
     * @param saleIdList 销售订单Id列表
     * @return 订单产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplierProductInvoiceVo> selectExportProductBySaleIds(@Param("saleIdList") List<Long> saleIdList);

    /**
     * 获取所有销售订单的国内数量信息
     *
     * @param saleIdList 销售订单Id列表
     * @return 订单产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplierProductInvoiceVo> selectDomesticProductBySaleIds(@Param("saleIdList") List<Long> saleIdList);

    /**
     * 获取所有销售订单的赠品数量信息
     *
     * @param saleIdList 销售订单Id列表
     * @return 订单产品信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplierProductInvoiceVo> selectGiftProductBySaleIds(@Param("saleIdList") List<Long> saleIdList);

    /**
     * 批量插入发票产品SKU信息
     *
     * @param invoiceProductSkus
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatchInvoiceProductSku(@Param("invoiceProductSkus") List<WmsInvoiceProductSku> invoiceProductSkus);

    /**
     * 获取所有售后订单的绑定数量信息
     *
     * @param afterSaleIdList 售后订单Id列表
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSupplierProductInvoiceVo> selectAfterSaleProductBySaleIds(@Param("afterSaleIdList") List<Long> afterSaleIdList);

}
