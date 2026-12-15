package com.huake.erp.follower.dao;

import com.huake.erp.follower.vo.resp.SaleOrderCommonInfoRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 跟单分配数据查询Mapper
 * 查询销售订单中的跟单员相关数据
 *
 * @author system
 * @since 2026-04-10
 */
@Mapper
public interface FollowerAllocationMapper {

    /**
     * 查询客户主体最后一次有效订单的跟单员ID
     * 根据订单类型区分查询：1-内销仅查内销表，2-出口仅查出口表
     *
     * @param customerId 客户ID
     * @param orgId      组织ID
     * @param tenantId   租户ID
     * @param orderType  订单类型：1-内销，2-出口
     * @return 跟单员ID
     */
    Long selectLastFollowerByCustomerId(@Param("customerId") Long customerId,
                                        @Param("orgId") Long orgId,
                                        @Param("tenantId") Long tenantId,
                                        @Param("orderType") Integer orderType);

    /**
     * 统计各跟单员在最近30天内未完成和执行中的订单数量
     * 根据订单类型区分查询：1-内销仅查内销表，2-出口仅查出口表
     * 不包含"已完成"(3)、"已关闭"(4)、"已作废"(5)
     *
     * @param followerUserIds 跟单员ID列表
     * @param orgId           组织ID
     * @param tenantId        租户ID
     * @param days            统计天数(30)
     * @param orderType       订单类型：1-内销，2-出口
     * @return 跟单员ID -> 订单数量 映射
     */
    List<Map<String, Object>> selectFollowerOrderCount(@Param("followerUserIds") List<Long> followerUserIds,
                                                       @Param("orgId") Long orgId,
                                                       @Param("tenantId") Long tenantId,
                                                       @Param("days") int days,
                                                       @Param("orderType") Integer orderType);

    List<Map<String, Object>> selectSupplyOrderCount(@Param("userIds") List<Long> userIds,
                                                     @Param("orgId") Long orgId,
                                                     @Param("days") int days);

    List<Map<String, Object>> selectPurchaseOrderCount(@Param("userIds") List<Long> userIds,
                                                       @Param("orgId") Long orgId,
                                                       @Param("days") int days);

    SaleOrderCommonInfoRespVo selectSaleOrderCommonInfo(@Param("orderId") Long orderId);

    Long selectSaleIdBySupplyOrderId(@Param("supplyOrderId") Long supplyOrderId);

    /**
     * 查询出运计划单最后一次制单人
     * 按更新时间倒序，获取最近一个非空的制单人
     *
     * @param saleId 销售订单ID
     * @param orgId  组织ID
     * @return 制单人ID
     */
    Long selectLastShipmentPlanCreatorBySaleId(@Param("saleId") Long saleId,
                                                @Param("orgId") Long orgId);

    /**
     * 查询报关单证最后一次制单人
     * 按更新时间倒序，获取最近一个非空的制单人
     *
     * @param saleId 销售订单ID
     * @param orgId  组织ID
     * @return 制单人ID
     */
    Long selectLastCustomsDocCreatorBySaleId(@Param("saleId") Long saleId,
                                             @Param("orgId") Long orgId);

    /**
     * 统计各物流制单员在最近N天内负责的出运计划单数量
     *
     * @param userIds 制单员ID列表
     * @param orgId   组织ID
     * @param days    统计天数
     * @return 制单员ID -> 订单数量 映射
     */
    List<Map<String, Object>> selectShipmentOrderCount(@Param("userIds") List<Long> userIds,
                                                        @Param("orgId") Long orgId,
                                                        @Param("days") int days);

    /**
     * 统计各物流制单员在最近N天内负责的未完成报关单证数量
     * 未完成状态：document_status = 1
     *
     * @param userIds 制单员ID列表
     * @param orgId   组织ID
     * @param days    统计天数
     * @return 制单员ID -> 订单数量 映射
     */
    List<Map<String, Object>> selectUnfinishedCustomsDocCount(@Param("userIds") List<Long> userIds,
                                                               @Param("orgId") Long orgId,
                                                               @Param("days") int days);

    /**
     * 查询采购询价单的报价人ID列表
     * 联查采购询价单询价产品信息和报价产品信息，根据询价产品和报价产品联查报价状态已报价的报价信息表，获取报价人列表
     *
     * @param purInquiryId 采购询价单ID
     * @param pdIds        产品ID列表
     * @return 报价人ID列表
     */
    List<Long> queryPurInquiryUserIds(@Param("purInquiryId") Long purInquiryId,
                                      @Param("pdIds") List<Long> pdIds);

    /**
     * 通过销售订单ID查询关联的采购询价单ID
     * 支持两条路径：
     * 1. 销售订单 → 销售询价单 → 采购询价单
     * 2. 销售订单 → 销售报价单 → 销售询价单 → 采购询价单
     *
     * @param saleId   销售订单ID
     * @param saleType
     * @return 采购询价单ID
     */
    Long queryPurInquiryIdBySaleId(@Param("saleId") Long saleId,
                                   @Param("saleType") Integer saleType);
}
