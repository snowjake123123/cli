package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanProductReqVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanProductHistoryVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-05
 */
@Mapper
public interface BizSupplyPlanProductMapper extends BaseMapper<BizSupplyPlanProduct> {

    /**
     * 根据spuId获取历史sku信息
     *
     * @param supplierId 供货计划单id
     * @return 满足条件的信息列表
     */
    List<BizSupplyPlanProductHistoryVo> getHistoryPdsBySpuId(@Param("supplierId") Long supplierId);


    /**
     * 获取最新的供应商ID
     *
     * @param pdIds      产品ID集合
     * @param customerId 客户ID
     */
    Long getLatestSupplierId(@Param("pdIds") List<Long> pdIds, @Param("customerId") Long customerId, @Param("orgId") Long orgId);

    /**
     * 查询销售订单对应供货计划单的供货方式
     *
     * @param saleId 销售订单id
     */
    Set<Integer> getStockUpBySaleId(@Param("saleId") Long saleId);

    List<BizSupplyPlanProduct> listBySupplyPlanIds(@Param("ids") List<Long> ids);

    /**
     * 查询源单快照信息
     *
     * @param sourceOrderId 源单id
     * @param saleType      源单类型
     * @return 源单快照信息
     */
    List<BizSupplyPlanProduct> selectSupplyPlanProductSnapshot(@Param("sourceOrderId") Long sourceOrderId, @Param("saleType") Integer saleType);

    /**
     * 分页查询
     *
     * @param reqVo 查询参数
     * @return 分页列表数据
     */
    Page<BizSupplyPlanProduct> page(@Param("page") Page<BizSupplyPlanProduct> page, @Param("reqVo") BizSupplyPlanProductReqVo reqVo);

    /**
     * 获取供货计划单产品信息
     *
     * @param supplyId 供货计划单ID
     * @return 供货计划单产品信息
     */
    List<BizSupplyPlanProduct> getProductBySupplyPlanId(@Param("supplyId") Long supplyId);

    /**
     * 按供货计划单id物理删除产品行
     *
     * @param supplyPlanIds 供货计划单id集合
     */
    void physicalDeleteBySupplyPlanIds(@Param("supplyPlanIds") List<Long> supplyPlanIds);
}
