package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.vo.req.BizProductionSelectProductReq;
import com.huake.erp.business.vo.req.BizPurchaseSelectProductReq;
import com.huake.erp.business.vo.req.BizSupplyReturnProductPageVo;
import com.huake.erp.business.vo.resp.BizProductionReturnProductListVo;
import com.huake.erp.business.vo.resp.BizPurchaseReturnProductListVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 供应退货产品信息数据库访问层。
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Mapper
public interface BizSupplyReturnProductMapper extends BaseMapper<BizSupplyReturnProduct> {
    /**
     * 选择采购订单的产品-分页查询
     *
     * @param req    查询条件
     * @param pageVo 分页参数
     * @return 查询结果
     */
    Page<BizPurchaseReturnProductListVo> pagePurchaseProductForSelect(@Param("req") BizPurchaseSelectProductReq req,
                                                                      Page<BizPurchaseReturnProductListVo> pageVo);

    /**
     * 选择生产订单的产品-分页查询
     *
     * @param req    查询条件
     * @param pageVo 分页参数
     * @return 查询结果
     */
    Page<BizProductionReturnProductListVo> pageProductionProductForSelect(
            @Param("req") BizProductionSelectProductReq req,
            Page<BizProductionReturnProductListVo> pageVo);

    /**
     * 查询采购订单的产品信息 - 实时获取已退货数量
     *
     * @param billId          单据ID
     * @param needNewestCount
     * @return 结果
     */
    List<BizSupplyReturnProduct> listPurchaseByBillWithReturnedCount(@Param("billId") Long billId,
                                                                   @Param("needNewestCount") boolean needNewestCount);

    List<BizSupplyReturnProduct> listProductionByBillWithReturnedCount(@Param("billId") Long billId);

    @MapKey("pd_id")
    Map<Long, Map<String, Object>> getReturnedNumByPdIds(@Param("pdIds") List<Long> pdIds,
                                                         @Param("startDate") Date startDate,
                                                         @Param("endDate") Date endDate,
                                                         @Param("orgId") Long orgId);

    @MapKey("sku_pd_id")
    Map<Long, Map<String, Object>> getReturnedNumBySkuIds(@Param("skuIds") List<Long> skuIds,
                                                          @Param("startDate") Date startDate,
                                                          @Param("endDate") Date endDate,
                                                          @Param("orgId") Long orgId);

    List<BizSupplyReturnProduct> getPurchaseReturns(@Param("sourceOrderIds") List<Long> sourceOrderIds);

    Page<BizSupplyReturnProduct> pageByBill(Page<BizSupplyReturnProduct> page, @Param("req") BizSupplyReturnProductPageVo productPageVo);

    List<BizSupplyReturnProduct> listByBillId(@Param("billId") Long billId);

    /**
     * 查询供应退货产品对应采购产品的本位币单价，生产退货不读取废弃单价。
     *
     * @param billId 供应退货单 ID
     * @return 退货产品行及采购本位币单价，生产退货单价为空
     */
    List<BizSupplyReturnProduct> listBusinessUnitPrices(@Param("billId") Long billId);

    List<BizSupplyReturnProduct> listByBillIds(@Param("billIds") List<Long> billIds);

}
