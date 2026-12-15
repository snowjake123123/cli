package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelCompanion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 差旅报销行程同行人员表(FmsExpenseApplyTravelCompanion)表数据库访问层
 *
 * @author sunxk
 * @since 2026-06-01
 */
@Mapper
public interface FmsExpenseApplyTravelCompanionMapper extends BaseMapper<FmsExpenseApplyTravelCompanion> {

    /**
     * 根据行程ID批量查询同行人员
     *
     * @param travelIds 行程ID列表
     * @return 同行人员列表
     */
    List<FmsExpenseApplyTravelCompanion> queryCompanionsByTravelIds(@Param("list") List<Long> travelIds);
}
