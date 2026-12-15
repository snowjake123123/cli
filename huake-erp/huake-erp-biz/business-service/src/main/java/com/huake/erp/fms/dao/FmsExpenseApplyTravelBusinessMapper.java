package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelBusiness;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 差旅报销行程业务对象表(FmsExpenseApplyTravelBusiness)表数据库访问层
 *
 * @author sunxk
 * @since 2026-06-18
 */
@Mapper
public interface FmsExpenseApplyTravelBusinessMapper extends BaseMapper<FmsExpenseApplyTravelBusiness> {

    /**
     * 根据行程ID批量查询业务对象
     *
     * @param travelIds 行程ID列表
     * @return 业务对象列表
     */
    List<FmsExpenseApplyTravelBusiness> queryBusinessesByTravelIds(@Param("list") List<Long> travelIds);
}
