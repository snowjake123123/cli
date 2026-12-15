package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoConferenceTemplateUserDept;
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
public interface CoConferenceTemplateUserDeptMapper extends BaseMapper<CoConferenceTemplateUserDept> {
    int saveBatchSql(@Param("list") List<CoConferenceTemplateUserDept> participants);

    void deleteByTemplateIds(@Param("templateIds") List<Long> templateIds, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<CoConferenceTemplateUserDept> selectListByTemplateIds(@Param("templateIds") List<Long> templateIds,
                                                               @Param("orgId") Long orgId);
}
