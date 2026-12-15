package com.huake.erp.business.dao;

import com.huake.erp.business.vo.req.BizSupplyPlanProductVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-28
 */
@Mapper
public interface BizAutoGenerationOrderMapper {


    /**
     * 根据订单id获取本组织备货总量大于0的产品信息
     *
     * @param formId      订单id
     * @param stockUpList 备货方式
     * @param orgId       当前组织id
     * @return 产品信息
     */
    List<BizSupplyPlanProductVo> selectProductByOrderId(@Param("formId") Long formId,
                                                     @Param("stockUpList") List<Integer> stockUpList,
                                                     @Param("orgId") Long orgId);

    /**
     * 根据赠品单id获取订单所有产品信息
     *
     * @param formId 赠品单id
     * @return 产品信息
     */
    List<BizSupplyPlanProductVo> selectGiveawayProductByOrderId(@Param("formId") Long formId);
}
