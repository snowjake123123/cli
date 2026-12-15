package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoPlanParticipants;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 计划参与人关联表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoPlanParticipantsMapper extends BaseMapper<CoPlanParticipants> {

    @InterceptorIgnore(tenantLine = "true")
    List<CoPlanParticipants> selectListByPlanIds(@Param("planIds") List<Long> planIds,
                                                 @Param("type") Integer type,
                                                 @Param("orgId") Long orgId);

    int saveBatchSql(@Param("list") List<CoPlanParticipants> participants);

    void deleteByPlanIds(@Param("planIds") List<Long> planIds, @Param("orgId") Long orgId);
}
