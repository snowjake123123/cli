package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanProductHistoryVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanProductSkuHistoryVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyProductLatestVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-05
 */
@Mapper
public interface BizSupplyPlanGenerateMapper extends BaseMapper<BizSupplyPlanBase> {

    /**
     * 获取最新供货计划单产品信息列表
     *
     * @param pdIds      需要匹配的产品信息
     * @param customerId 客户id
     * @param orgId
     * @return 最新供货计划单产品信息列表
     */
    List<BizSupplyProductLatestVo> getLatestSupplyByCustomerAndProduct(@Param("pdIds") List<Long> pdIds, @Param("customerId") Long customerId, @Param("orgId") Long orgId);

    /**
     * 获取产品对应的sku信息
     *
     * @param productIdList 产品id集合
     * @return 供货计划单产品关联列表
     */
    List<BizSupplyPlanProductHistoryVo> getHistoryProduct(@Param("productIdList") List<Long> productIdList);

    /**
     * 根据产品信息以及订单信息查询询价单询价产品信息
     *
     * @param billType 单据类型
     * @param billId   订单id
     * @param pdIds    产品id集合
     * @param orgId    组织id
     * @return 符合条件的产品信息
     */
    List<BizSupplyPlanProductSkuHistoryVo> selectQuoteByOrderAndProduct(@Param("billType") Integer billType, @Param("billId") Long billId,
                                                                        @Param("pdIds") List<Long> pdIds, @Param("orgId") Long orgId);

    /**
     * 根据产品id获取有效的sku信息
     *
     * @param pdIds 产品id集合
     * @param orgId 当前组织id
     * @return 有效的产品sku信息
     */
    List<BizSupplyPlanProductSkuHistoryVo> selectSkuByPdId(@Param("pdIds") List<Long> pdIds, @Param("orgId") Long orgId);
}
