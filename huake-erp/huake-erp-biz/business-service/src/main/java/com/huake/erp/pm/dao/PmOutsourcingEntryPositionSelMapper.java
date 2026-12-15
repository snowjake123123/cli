package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntryPositionSel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外入库单仓位选择表(PmOutsourcingEntryPositionSel)表数据库访问层
 *
 * @author kimi
 * @since 2025-08-01
 */
@Mapper
public interface PmOutsourcingEntryPositionSelMapper extends BaseMapper<PmOutsourcingEntryPositionSel> {


    List<PmOutsourcingEntryPositionSel> getProductPos(@Param("pdRelatedId") Long pdRelatedId);

    List<PmOutsourcingEntryPositionSel> getProductPosByOrderId(@Param("orderId") Long orderId);

    List<PmOutsourcingEntryPositionSel> getProductPosByProductIds(@Param("productIds") List<Long> productIds);
}

