package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.vo.req.AdvancedVo;
import com.huake.erp.business.vo.req.BizExportOrderProductPageVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAndCostRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountVo;
import com.huake.erp.business.vo.resp.SaleOrderPdInfoVo;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceVo;
import com.huake.erp.product.vo.req.ProductSalesAnalysisReqVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 出口订单产品信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Mapper
public interface BizExportOrderProductMapper extends BaseMapper<BizExportOrderProduct> {

    /**
     * 根据产品ID集统计购买的客户数
     *
     * @param pdIds
     * @param orgId
     * @param orderDateBegin
     * @return
     */
    Integer sumCustomerByPdIds(@Param("pdIds") List<Long> pdIds, @Param("orgId") Long orgId, @Param("orderDateBegin") Date orderDateBegin);

    /**
     * 条件查询产品ID集
     * <p>服务于产品销量分析报表，定制化接口</p>
     *
     * @param analysisReqVo 查询条件
     * @return
     */
    List<Long> listPdId(@Param("analysisReqVo") ProductSalesAnalysisReqVo analysisReqVo);

    /**
     * 通过【产品ID集】查询成功转化为出口订单的订单个数
     *
     * @param pdIds          产品ID集
     * @param orgId          组织ID
     * @param orderDateBegin 单据日期开始
     * @param orderDateEnd   单据日期结束
     * @return
     */
    @MapKey("pd_id")
    List<Map<String, Object>> listOrderPdNumByPdIds(@Param("pdIds") List<Long> pdIds, @Param("orgId") Long orgId,
                                                    @Param("orderDateBegin") Date orderDateBegin, @Param("orderDateEnd") Date orderDateEnd);

    /**
     * 条件查询订单及订单产品信息
     * <p>服务于产品销量分析报表，定制化接口</p>
     *
     * @param analysisReqVo     查询条件
     * @param maxOrderProductId 最大ID值
     * @return
     */
    List<SaleOrderPdInfoVo> listOrderPdInfo(@Param("analysisReqVo") ProductSalesAnalysisReqVo analysisReqVo, @Param("maxOrderProductId") Long maxOrderProductId);

    /**
     * 根据出口订单id查询对应的产品信息
     *
     * @param page          分页信息
     * @param productPageVo 查询条件
     * @return 出口订单对应的产品信息
     */
    Page<BizExportOrderProduct> pageExportOrderProduct(@Param("page") Page<BizExportOrderProduct> page,
                                                       @Param("record") BizExportOrderProductPageVo productPageVo);

    /**
     * 根据订单id获取销售报价单id集合
     *
     * @param idList 出口订单id集合
     * @return 销售报价单id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectQuotationIdsByExportOdIds(@Param("exportOdIds") List<Long> idList);

    List<BizSaleOrderProductCountVo> selectProductCountByOrderId(@Param("orderIds") List<Long> orderIds);

    List<BizSaleOrderProductCountVo> findProductNum(@Param("orderIds") List<Long> orderIds,
                                                    @Param("advanced") AdvancedVo advanced);


    /**
     * 出口订单备货记录-供货计划单分支
     *
     * @param orderId 出口订单id
     * @return {@link BizProductEntryTraceVo }
     */
    List<BizProductEntryTraceVo> getWarehousingRecordWithSupply(@Param("orderId") Long orderId);


    /**
     * 出口订单备货记录-无供货计划单分支
     *
     * @param orderId 出口订单id
     * @return {@link BizProductEntryTraceVo }
     */
    List<BizProductEntryTraceVo> getWarehousingRecordWithOutSupply(@Param("orderId") Long orderId);

    List<BizExportOrderProduct> selectPdIdAndUnitPrice(@Param("exportOrderIdList") List<Long> exportOrderIdList);


    @InterceptorIgnore(tenantLine = "true")
    List<BizExportOrderProduct> getProductByExportOrderIds(@Param("orderIds") List<Long> orderIds);

    List<BizExportOrderProduct> selectProductByOrderPdId(@Param("orderIds") List<Long> orderIds,
                                                         @Param("pdIds") List<Long> pdIds);

    /**
     * 按订单id集合查询产品数量明细（仅含 export_od_id/quantity/giveaway_count 三列，供全赠品判断使用，不触发快照与库存填充）
     *
     * @param orderIds 订单id集合
     * @return 产品数量明细
     */
    List<BizExportOrderProduct> selectQuantityAndGiftByOrderIds(@Param("orderIds") List<Long> orderIds);

    List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderId(@Param("orderId") Long saleOrderId);

    List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderIds(@Param("orderIds") List<Long> exportOrderIds);
}
