package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrTalkRuleScope;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 面谈规则适用范围 Mapper
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Mapper
public interface HrTalkRuleScopeMapper extends BaseMapper<HrTalkRuleScope> {

    /**
     * 物理删除规则适用范围，释放重写所需的业务唯一键。
     *
     * @param ruleId 规则id
     * @return 影响行数
     */
    @Delete("DELETE FROM hr_talk_rule_scope WHERE rule_id = #{ruleId}")
    int physicalDeleteByRuleId(@Param("ruleId") Long ruleId);
}
