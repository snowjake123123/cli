package com.huake.erp.pm.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 委外订单-产品信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Mapper
public interface PmOutsourcingOrderProductMapper extends JhBaseMapper<PmOutsourcingOrderProduct> {

    List<PmOutsourcingOrderProduct> getProductByOrderId(@Param("orderId") Long orderId);

    /**
     * 按供货计划单统计委外订单已入库数量：同一销售订单拆成多张供货计划单时，
     * 按销售订单统计会把他单已入库量抵到本单，导致本单需冻结量算成 0 不补占。
     *
     * @param supplyPlanId 供货计划单ID
     * @param skuIds       SKU ID集合
     * @return 各 SKU 已入库数量
     */
    List<PmOutsourcingOrderProduct> queryEntryInCountBySupplyPlanId(@Param("supplyPlanId") Long supplyPlanId,
                                                                    @Param("skuIds") Set<Long> skuIds);
}
