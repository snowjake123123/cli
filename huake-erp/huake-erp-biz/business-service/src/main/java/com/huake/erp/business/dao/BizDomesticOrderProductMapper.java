package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseReqVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderAndProductVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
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
 * 内销订单产品信息表;(biz_domestic_order_product)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-03-06
 */
@Mapper
public interface BizDomesticOrderProductMapper extends BaseMapper<BizDomesticOrderProduct> {

    /**
     * 根据产品ID集统计购买的客户数
     *
     * @param pdIds          产品id集合
     * @param orgId          组织id
     * @param orderDateBegin 开始时间
     */
    Integer sumCustomerByPdIds(@Param("pdIds") List<Long> pdIds, @Param("orgId") Long orgId, @Param("orderDateBegin") Date orderDateBegin);

    /**
     * 条件查询产品ID集
     * <p>服务于产品销量分析报表，定制化接口</p>
     *
     * @param analysisReqVo 查询条件
     */
    List<Long> listPdId(@Param("analysisReqVo") ProductSalesAnalysisReqVo analysisReqVo);

    /**
     * 通过【产品ID集】查询成功转化为内销订单的订单个数
     *
     * @param pdIds          产品ID集
     * @param orgId          组织ID
     * @param orderDateBegin 单据日期开始
     * @param orderDateEnd   单据日期结束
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
     */
    List<SaleOrderPdInfoVo> listOrderPdInfo(@Param("analysisReqVo") ProductSalesAnalysisReqVo analysisReqVo, @Param("maxOrderProductId") Long maxOrderProductId);


    /**
     * 根据订单id查询对应的产品信息列表
     *
     * @param orderId 订单id
     * @param page    分页工具
     * @return 产品列表
     */
    Page<BizDomesticOrderProduct> selectProductList(@Param("orderId") Long orderId, Page<BizDomesticOrderProduct> page);

    List<BizDomesticOrderProductDetailRespVo> selectProductDetailList(@Param("orderId") Long orderId);

    /**
     * @param orderIds 订单id
     */
    List<BizSaleOrderProductCountVo> selectProductCountByOrderId(@Param("orderIds") List<Long> orderIds);

    List<BizSaleOrderProductCountVo> findProductNum(@Param("orderIds") List<Long> orderIds,
                                                    @Param("searchCriteria") BizDomesticOrderBaseReqVo.AdvancedSearch searchCriteria);


    /**
     * 内销订单备货记录-供货计划单分支
     *
     * @param orderId 内销订单id
     * @return {@link BizProductEntryTraceVo }
     */
    List<BizProductEntryTraceVo> getWarehousingRecordWithSupply(@Param("orderId") Long orderId);

    /**
     * 内销订单备货记录-无供货计划单分支
     *
     * @param orderId 内销订单id
     * @return {@link BizProductEntryTraceVo }
     */
    List<BizProductEntryTraceVo> getWarehousingRecordWithOutSupply(@Param("orderId") Long orderId);

    @InterceptorIgnore(tenantLine = "true")
    List<BizDomesticOrderAndProductVo> getOrderAndProductsByIds(@Param("orderIds") List<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizDomesticOrderProduct> getProductByDomesticOrderIds(@Param("orderIds") List<Long> orderIds);

    List<BizDomesticOrderProduct> selectProductByOrderPdId(@Param("orderIds") List<Long> orderIds,
                                                           @Param("pdIds") List<Long> pdIds);
    List<BizDomesticOrderProduct> selectProductByOrderSpuSnapshotIds(@Param("orderIds") List<Long> orderIds,
                                                           @Param("spuSnapshotIds") List<Long> spuSnapshotIds);

    /**
     * 按订单id集合查询产品数量明细（仅含 order_id/count/giveaway_count 三列，供全赠品判断使用，不触发快照与库存填充）
     *
     * @param orderIds 订单id集合
     * @return 产品数量明细
     */
    List<BizDomesticOrderProduct> selectCountAndGiftByOrderIds(@Param("orderIds") List<Long> orderIds);

    List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderId(@Param("orderId") Long saleOrderId);
    List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderIds(@Param("orderIds") List<Long> saleOrderIds);
}
