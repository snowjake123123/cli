package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeEvaluationDecision;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 职级评估决策 Mapper
 *
 * @author lwk
 * @since 2026-07-02
 */
@Mapper
public interface HrGradeEvaluationDecisionMapper extends BaseMapper<HrGradeEvaluationDecision> {

    /**
     * 批量统计每个评委的决策数量
     * 返回 Map<evaluatorId, decisionCount>
     *
     * @param evaluationId 评估ID
     * @return 评委ID -> 决策数量的映射
     */
    Long countGroupByEvaluator(@Param("evaluationId") Long evaluationId);
}
