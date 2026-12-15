package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.pm.entity.PmProductionEntryPositionSel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产入库单仓位选择表(PmProductionEntryPositionSel)表数据库访问层
 *
 * @author kimi
 * @since 2025-07-10
 */
@Mapper
public interface PmProductionEntryPositionSelMapper extends BaseMapper<PmProductionEntryPositionSel> {


    List<PmProductionEntryPositionSel> getProductPos(@Param("pdRelatedId") Long pdRelatedId);

    List<PmProductionEntryPositionSel> getProductPosByOrderId(@Param("orderId") Long orderId);

    List<PmProductionEntryPositionSel> getProductPosByProductIds(@Param("productIds") List<Long> productIds);
}

