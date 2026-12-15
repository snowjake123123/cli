package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrGradeEvaluationRecord;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 职级评估记录 Mapper
 *
 * @author lwk
 * @since 2026-07-02
 */
@Mapper
public interface HrGradeEvaluationRecordMapper extends BaseMapper<HrGradeEvaluationRecord> {

    /**
     * 查询评估记录（关联评委姓名）
     */
    List<HrGradeEvaluationRecord> selectRecordsByEvaluationId(@Param("evaluationId") Long evaluationId);

    /**
     * 查询评估记录（关联评委姓名）
     */
    List<HrGradeEvaluationRecord> selectRecordsByEvaluationIdAndEvaluatorIds(@Param("evaluationId") Long evaluationId, @Param("evaluatorIds") List<Long> evaluatorIds);

    /**
     * 查询评估负责人自己的评估记录（关联评委姓名）
     *
     * @param evaluationId 评估id
     * @return
     */
    @DataScope(tableAlias = "r", tableColumn = "evaluator_id")
    List<HrGradeEvaluationRecord> selectResponsibleRecordsByEvaluationId(@Param("evaluationId") Long evaluationId);

    Long countRecordsByEvaluator(@Param("evaluationId") Long evaluationId);

    /**
     * 批量查询多个评委的最新评估记录
     * 使用子查询获取每个评委的最新记录
     *
     * @param evaluationId 评估ID
     * @param evaluatorIds 评委ID列表
     * @return 每个评委的最新评估记录列表
     */
    List<HrGradeEvaluationRecord> selectLatestRecordsByEvaluators(
            @Param("evaluationId") Long evaluationId,
            @Param("evaluatorIds") List<Long> evaluatorIds);

    /**
     * 判断指定评委是否对该评估评过分
     *
     * @param evaluationId 评估ID
     * @param evaluatorId  评委ID
     * @return 是否已有评分记录
     */
    Boolean existsRecord(@Param("evaluationId") Long evaluationId, @Param("evaluatorId") Long evaluatorId);

    @DataScope(tableAlias = "r", tableColumn = "evaluator_id")
    Boolean existsResponsibleRecord(@Param("evaluationId") Long evaluationId, @Param("paramVo") PermissionParamVo permissionParamVo);
}
