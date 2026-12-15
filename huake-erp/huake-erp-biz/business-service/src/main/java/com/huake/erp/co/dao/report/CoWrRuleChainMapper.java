package com.huake.erp.co.dao.report;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.report.CoWrRuleChain;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 工作报告中心-规则汇报链明细 Mapper 接口
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Mapper
public interface CoWrRuleChainMapper extends BaseMapper<CoWrRuleChain> {

    /**
     * 按规则ID查询汇报链明细（按 seq 升序）
     *
     * @param ruleId 规则ID
     * @return 汇报链明细
     */
    List<CoWrRuleChain> selectByRuleId(@Param("ruleId") Long ruleId);

    /**
     * 按规则ID逻辑删除汇报链明细
     *
     * @param ruleId 规则ID
     * @return 影响行数
     */
    int deleteByRuleId(@Param("ruleId") Long ruleId);
}
