package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.vo.resp.WmsOrderTraceRespVo;
import com.huake.erp.wms.vo.resp.WmsOrderTraceTable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 业务-订单溯源表(WmsOrderTrace) 数据库访问层
 *
 * @author wangkai
 * @since 2023-05-05
 */
@Mapper
public interface WmsOrderTraceMapper extends BaseMapper<WmsOrderTrace> {

    /**
     * 查询原料责任订单的供货计划叶节点；断链、环路和超深节点也返回供调用方拒绝猜根。
     *
     * @param orderType 当前责任订单类型
     * @param orderId 当前责任订单 ID
     * @param orgId 当前组织
     * @return 上游叶节点，只有全部指向唯一供货计划才能提升销售源头
     */
    List<WmsOrderTrace> selectMaterialOriginLeaves(@Param("orderType") Integer orderType,
                                                  @Param("orderId") Long orderId, @Param("orgId") Long orgId);

    /**
     * 批量新增或更新
     *
     * @param list 订单追溯记录
     */
    void batchInsertOrUpdate(@Param("list") List<WmsOrderTrace> list);

    /**
     * 订单追溯 - 从当前订单始追溯任意环节订单
     *
     * @param direction   追溯方向 全部0/向前追溯1/向后追溯2 WmsOrderTraceDirectionEnum
     * @param targetTypes 目标订单类型集合
     * @param orderId     当前订单id
     * @return 订单追溯记录
     */
    List<WmsOrderTrace> queryTrace(@Param("direction") Integer direction,
                                   @Param("targetTypes") List<Integer> targetTypes,
                                   @Param("orderId") Long orderId);

    List<WmsOrderTrace> queryTraces(@Param("direction") Integer direction,
                                   @Param("targetTypes") List<Integer> targetTypes,
                                   @Param("orderIds") List<Long> orderIds);

    List<WmsOrderTraceRespVo> queryTracesWithOrderIds(@Param("direction") Integer direction,
                                          @Param("targetTypes") List<Integer> targetTypes,
                                          @Param("orderIds") List<Long> orderIds);

    /**
     * 订单追溯 - 从当前订单的顶级订单开始追溯所有
     *
     * @param targetTypes 目标订单类型集合
     * @param orderIds    顶级订单id
     * @return 订单追溯记录
     */
    List<WmsOrderTrace> queryTraceAll(@Param("targetTypes") List<Integer> targetTypes,
                                      @Param("orderIds") Collection<Long> orderIds);

    /**
     * 查询前置订单
     *
     * @param orderId 当前订单id
     * @return 订单追溯记录
     */
    List<WmsOrderTrace> getPre(@Param("orderId") Long orderId);

    /**
     * 查询顶级订单
     *
     * @param orderIds 当前订单ids
     * @return 订单追溯记录
     */
    List<WmsOrderTrace> getFirst(@Param("orderIds") List<Long> orderIds);

    /**
     * 查询关联订单-表格数据
     *
     * @return 表格数据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsOrderTraceTable> getTable(@Param("orders") List<WmsOrderTrace> orders,
                                      @Param("keyword") String keyword);

    /**
     * 批量查询订单
     *
     * @param orderList 订单id集合
     * @return 订单集合
     */
    List<WmsOrderTrace> queryByOrderIdList(@Param("orderList") List<Long> orderList);

    /**
     * 查询顶级（出口、内销、采购）订单
     *
     * @param orderIds 当前订单ids
     * @return 订单追溯记录
     */
    List<WmsOrderTrace> queryTracesForwardsAndPriority(@Param("orderIds") List<Long> orderIds);
}

