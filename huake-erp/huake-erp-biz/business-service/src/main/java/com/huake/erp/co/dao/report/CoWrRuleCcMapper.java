package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.report.CoWrRuleCc;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-规则抄送人明细 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrRuleCcMapper extends BaseMapper<CoWrRuleCc> {

    /**
     * 按规则ID查询抄送人明细
     *
     * @param ruleId 规则ID
     * @return 抄送人明细
     */
    List<CoWrRuleCc> selectByRuleId(@Param("ruleId") Long ruleId);

    /**
     * 按规则ID逻辑删除抄送人明细
     *
     * @param ruleId 规则ID
     * @return 影响行数
     */
    int deleteByRuleId(@Param("ruleId") Long ruleId);
}
