package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.PerfEvaluatorObviousComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 绩效评估评估小结 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Mapper
public interface PerfEvaluatorObviousCommentMapper extends BaseMapper<PerfEvaluatorObviousComment> {

    /**
     * 根据评估id查询评估小结
     *
     * @param evaluationId 评估id
     * @return 评估小结
     */
    List<PerfEvaluatorObviousComment> selectByEvaluationId(@Param("evaluationId") Long evaluationId);
}
