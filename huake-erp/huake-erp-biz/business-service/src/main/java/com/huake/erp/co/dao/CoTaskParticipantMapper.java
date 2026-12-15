package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoTaskParticipant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 任务参与人关联表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoTaskParticipantMapper extends BaseMapper<CoTaskParticipant> {

    int saveBatchSql(@Param("list") List<CoTaskParticipant> participants);

    @InterceptorIgnore(tenantLine = "true")
    List<CoTaskParticipant> selectListByTaskIds(@Param("taskIds") List<Long> taskIds,
                                                @Param("type") Integer type,
                                                @Param("orgId") Long orgId);

    void deleteByTaskIds(@Param("taskIds") List<Long> taskIds, @Param("orgId") Long orgId);
}
