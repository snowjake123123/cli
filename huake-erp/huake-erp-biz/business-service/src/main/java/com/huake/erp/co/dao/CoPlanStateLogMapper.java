package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoPlanStateLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 计划状态修改日志表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoPlanStateLogMapper extends BaseMapper<CoPlanStateLog> {


    void deleteByPlanIds(@Param("planIds") List<Long> planIds, @Param("orgId") Long orgId);
}
