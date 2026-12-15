package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSpu;
import com.huake.erp.business.vo.req.BizAfterSalesOrderProductPageVo;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.req.BizAfterSalesSelectSkuProductReq;
import com.huake.erp.business.vo.resp.AfterSalesProductForSaleOrderRespVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSkuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSpuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderListProductRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderProductSpuRespVo;
import com.huake.erp.business.vo.resp.sale.SaleOrderProductVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 售后服务产品信息表(BizSupplyReturnProduct)表数据库访问层
 *
 * @author jiangzc
 * @since 2024-12-04
 */
@Mapper
public interface BizAfterSalesOrderProductSpuMapper extends BaseMapper<BizAfterSalesOrderProductSpu> {


    Page<BizAfterSaleSpuProductSelectRespVo> pageAfterSaleProductForSelect(@Param("completeSupplyPlanIds") List<Long> completeSupplyPlanIds,
                                                                           @Param("keyword") String keyword,
                                                                           Page<BizAfterSaleSpuProductSelectRespVo> page);

    List<SaleOrderProductVO> selectSaleOrderProducts(@Param("req") BizAfterSalesSelectProductReq req);

    List<BizAfterSaleSkuProductSelectRespVo> saleProductSkuPageForSelect(@Param("req") BizAfterSalesSelectSkuProductReq req,
                                                                         @Param("supplyPlanIds") List<Long> supplyPlanIds);

    Page<BizAfterSalesOrderListProductRespVo> pageByBill(Page<BizAfterSalesOrderListProductRespVo> page, @Param("req") BizAfterSalesOrderProductPageVo productPageVo);

    Long countByBill(@Param("req") BizAfterSalesOrderProductPageVo productPageVo);


    List<BizAfterSalesOrderProductSpuRespVo> getSpuDetailsByBillId(@Param("billId") Long id);

    List<AfterSalesProductForSaleOrderRespVo> getProductsByOrderIds(@Param("afterSalesOrderIds") List<Long> afterSalesOrderIds);
}

