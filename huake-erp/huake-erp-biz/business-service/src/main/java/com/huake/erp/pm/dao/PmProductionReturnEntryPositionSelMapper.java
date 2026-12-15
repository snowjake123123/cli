package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.pm.entity.PmProductionReturnEntryPositionSel;
import com.huake.erp.pm.vo.resp.PmProductionReturnEffectiveRowVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 退料入库单仓位服务Mapper
 *
 * @author xiaokang
 * @since 2025-07-21
 */
@Mapper
public interface PmProductionReturnEntryPositionSelMapper extends BaseMapper<PmProductionReturnEntryPositionSel> {


    List<PmProductionReturnEntryPositionSel> getProductPos(@Param("pdRelatedId") Long pdRelatedId);

    List<PmProductionReturnEntryPositionSel> getProductPosByOrderId(@Param("orderId") Long orderId);

    /**
     * 汇总审批中、已完成退料单对某个来源物料行和来源批次的有效占用量。
     */
    List<PmProductionReturnEntryPositionSel> sumEffectiveReturnQuantity(
            @Param("sourceBillType") Integer sourceBillType,
            @Param("sourceBillId") Long sourceBillId,
            @Param("sourceMaterialLineId") Long sourceMaterialLineId,
            @Param("pdId") Long pdId,
            @Param("skuPdId") Long skuPdId,
            @Param("excludedEntryId") Long excludedEntryId);

    /**
     * 按来源物料行 + 批次一次性汇总来源单据下全部有效占用量，
     * 供保存/详情链路批量加载，避免逐产品循环查询。
     */
    List<PmProductionReturnEffectiveRowVo> sumEffectiveReturnQuantityBySource(
            @Param("sourceBillType") Integer sourceBillType,
            @Param("sourceBillId") Long sourceBillId,
            @Param("excludedEntryId") Long excludedEntryId);
}

