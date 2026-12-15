package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.vo.req.BizEcommerceOrderPageAdvancedReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 电商订单产品表Mapper
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Mapper
public interface BizEcommerceOrderProductMapper extends BaseMapper<BizEcommerceOrderProduct> {

    /**
     * 根据订单id查询产品主数据
     *
     * @param orderId                订单id
     * @param queryLiveOffShelfFlag  是否查询实时下架状态
     * @param offShelfType           下架类型
     * @return 产品列表
     */
    List<BizEcommerceOrderProduct> listWithSnapshotByOrderId(@Param("orderId") Long orderId,
                                                             @Param("queryLiveOffShelfFlag") boolean queryLiveOffShelfFlag,
                                                             @Param("offShelfType") Integer offShelfType);

    /**
     * 根据订单id分页查询产品主数据
     *
     * @param page                  分页参数
     * @param orderId               订单id
     * @param queryLiveOffShelfFlag 是否查询实时下架状态
     * @param offShelfType          下架类型
     * @return 产品分页
     */
    Page<BizEcommerceOrderProduct> pageWithSnapshotByOrderId(Page<BizEcommerceOrderProduct> page,
                                                             @Param("orderId") Long orderId,
                                                             @Param("queryLiveOffShelfFlag") boolean queryLiveOffShelfFlag,
                                                             @Param("offShelfType") Integer offShelfType);

    /**
     * 按订单汇总产品数量
     *
     * @param orderIds 订单id集合
     * @return 订单产品数量
     */
    List<BizSaleOrderProductCountVo> findProductNumsByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 按订单汇总命中产品数量及金额
     *
     * @param orderIds 订单id集合
     * @param advanced 产品筛选条件
     * @return 命中产品统计
     */
    List<BizSaleOrderProductCountVo> findHitProductNum(@Param("orderIds") List<Long> orderIds,
                                                       @Param("advanced") BizEcommerceOrderPageAdvancedReqVo advanced);
}
