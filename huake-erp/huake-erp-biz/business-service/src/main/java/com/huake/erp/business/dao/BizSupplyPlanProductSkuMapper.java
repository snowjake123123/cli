package com.huake.erp.business.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 供货计划产品sku信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2026-04-21
 */
@Mapper
public interface BizSupplyPlanProductSkuMapper extends JhBaseMapper<BizSupplyPlanProductSku> {

    /**
     * 删除供货计划单sku信息
     *
     * @param supplyPlanId 供货计划单id
     */
    void deleteBySupplyPlanId(@Param("supplyPlanId") Long supplyPlanId);

    /**
     * 根据产品id列表获取供货计划单sku信息
     *
     * @param productIdList 产品id列表
     * @return 供货计划单sku信息
     */
    List<BizSupplyPlanProductSku> getSupplyPlanProductSkuListByProductIdList(@Param("productIdList") List<Long> productIdList);

    /**
     * 批量插入供货计划单sku信息
     *
     * @param productSkuList 供货计划单sku信息
     */
    void insertBatch(@Param("productSkuList") List<BizSupplyPlanProductSku> productSkuList);

    /**
     * 按供货计划单id物理删除sku行
     *
     * @param supplyPlanIds 供货计划单id集合
     */
    void physicalDeleteBySupplyPlanIds(@Param("supplyPlanIds") List<Long> supplyPlanIds);
}
