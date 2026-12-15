package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.PerfExaminationRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 考核规则表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Mapper
public interface PerfExaminationRuleMapper extends BaseMapper<PerfExaminationRule> {

    /**
     * 根据组织获取考核规则
     *
     * @param orgId 组织ID
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    PerfExaminationRule getRuleByOrgId(@Param("orgId") Long orgId);

}
