package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoTaskTemplateParticipant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 任务参与部门关联表 Mapper 接口
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Mapper
public interface CoTaskTemplateParticipantMapper extends BaseMapper<CoTaskTemplateParticipant> {
    int saveBatchSql(@Param("list") List<CoTaskTemplateParticipant> participants);

    void deleteByTemplateIds(@Param("templateIds") List<Long> templateIds, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<CoTaskTemplateParticipant> selectListByTemplateIds(@Param("templateIds") List<Long> templateIds,
                                                            @Param("type") Integer type,
                                                            @Param("orgId") Long orgId);
}
