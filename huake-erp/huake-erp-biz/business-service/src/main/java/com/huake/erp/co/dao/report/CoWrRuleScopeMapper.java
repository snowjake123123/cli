package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.report.CoWrRuleScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-规则适用范围明细 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrRuleScopeMapper extends BaseMapper<CoWrRuleScope> {

    /**
     * 按规则ID集合查询适用范围明细
     *
     * @param ruleIds 规则ID集合
     * @return 适用范围明细
     */
    List<CoWrRuleScope> selectByRuleIds(@Param("ruleIds") List<Long> ruleIds);

    /**
     * 按规则ID查询适用范围明细
     *
     * @param ruleId 规则ID
     * @return 适用范围明细
     */
    List<CoWrRuleScope> selectByRuleId(@Param("ruleId") Long ruleId);

    /**
     * 按规则ID集合逻辑删除适用范围明细
     *
     * @param ruleIds 规则ID集合
     * @return 影响行数
     */
    int deleteByRuleIds(@Param("ruleIds") List<Long> ruleIds);
}
