package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoPlanKeyResults;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 计划关键结果表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoPlanKeyResultsMapper extends BaseMapper<CoPlanKeyResults> {


    void deleteByPlanIds(@Param("planIds") List<Long> planIds);

    Long selectKeyResultCountByPlanId(@Param("planId") Long planId);
}
