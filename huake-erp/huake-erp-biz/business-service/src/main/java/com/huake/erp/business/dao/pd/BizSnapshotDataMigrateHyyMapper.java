package com.huake.erp.business.dao.pd;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface BizSnapshotDataMigrateHyyMapper {

    /**
     * 查询赠品订单数据
     *
     * @return 赠品订单数据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvoiceProduct> selectGiftOrderSnapshot();

    /**
     * 赠品订单更新快照信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateGiftOrderSnapshot();

    /**
     * 查询出口订单无供货计划单据
     *
     * @return 出口订单无供货计划单据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvoiceProduct> selectExportOrderSkuSnapshot();

    /**
     * 查询内销订单无供货计划单据
     *
     * @return 内销订单无供货计划单据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsInvoiceProduct> selectDomesticOrderSkuSnapshot();

    /**
     * 更新出口订单生成的出运计划单的快照信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateExportOrderSnapShopData();

    /**
     * 更新内销订单生成的出运计划单的快照信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateDomesticOrderSnapShopData();

    /**
     * 出库检验单产品spu快照数据迁移
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateWmsOutQualityInspectionProduct();

    /**
     * 出库检验单产品sku快照数据迁移
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateWmsOutQualityInspectionSku();

}
