package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.PerfEvaluatorObviousRule;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousRuleDetailRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 绩效评估分数细则表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Mapper
public interface PerfEvaluatorObviousRuleMapper extends JhBaseMapper<PerfEvaluatorObviousRule> {

    /**
     * 批量插入绩效评估分数细则表
     *
     * @param perfEvaluatorObviousRuleList 绩效评估分数细则
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("perfEvaluatorObviousRuleList") List<PerfEvaluatorObviousRule> perfEvaluatorObviousRuleList);

    /**
     * 根据绩效评估id查询绩效评估分数细则
     *
     * @param evaluationId 考核方案id
     * @return 绩效评估分数细则
     */
    List<PerfEvaluatorObviousRuleDetailRespVo> selectByEvaluationId(Long evaluationId);
}
