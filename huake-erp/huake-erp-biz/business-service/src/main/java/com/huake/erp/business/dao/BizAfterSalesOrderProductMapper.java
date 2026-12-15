package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizAfterSalesOrderProduct;
import com.huake.erp.business.vo.req.BizAfterSalesOrderProductPageVo;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.req.BizAfterSalesSelectSkuProductReq;
import com.huake.erp.business.vo.resp.BizAfterSaleSkuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSpuProductSelectRespVo;
import com.huake.erp.business.vo.resp.sale.SaleOrderProductVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 售后服务产品信息表(BizSupplyReturnProduct)表数据库访问层
 *
 * @author jiangzc
 * @since 2024-12-04
 */
@Mapper
public interface BizAfterSalesOrderProductMapper extends BaseMapper<BizAfterSalesOrderProduct> {


    Page<BizAfterSaleSpuProductSelectRespVo> pageAfterSaleProductForSelect(@Param("completeSupplyPlanIds") List<Long> completeSupplyPlanIds,
                                                                           @Param("keyword") String keyword,
                                                                           Page<BizAfterSaleSpuProductSelectRespVo> page);

    List<SaleOrderProductVO> selectSaleOrderProducts(@Param("req") BizAfterSalesSelectProductReq req);

    List<BizAfterSaleSkuProductSelectRespVo> saleProductSkuPageForSelect(@Param("req") BizAfterSalesSelectSkuProductReq req,
                                                                         @Param("supplyPlanIds")  List<Long> supplyPlanIds);

    Page<BizAfterSalesOrderProduct> pageByBill(Page<BizAfterSalesOrderProduct> page, @Param("req") BizAfterSalesOrderProductPageVo productPageVo);

    List<BizAfterSalesOrderProduct> listByBillId(@Param("billId") Long id);

    @InterceptorIgnore(tenantLine = "true")
    List<BizAfterSalesOrderProduct> getAllTenantList();

    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateSnapshotId(@Param("afterSalesOrderProducts") List<BizAfterSalesOrderProduct> afterSalesOrderProducts);

    List<BizAfterSalesOrderProduct> listBySourceBillId(@Param("billId") Long id,
                                                       @Param("sourceBillId") Long sourceBillId,
                                                       @Param("sourceBillType") Integer sourceBillType,
                                                       @Param("skuPdIds") Set<Long> skuPdIds);



}

