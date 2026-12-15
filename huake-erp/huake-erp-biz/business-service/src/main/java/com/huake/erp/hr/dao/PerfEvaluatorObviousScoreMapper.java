package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.PerfEvaluatorObviousScore;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousScoreDetailRespVo;
import com.huake.erp.hr.vo.resp.PerfEvaluatorObviousScoreRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 绩效评估增减分表 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Mapper
public interface PerfEvaluatorObviousScoreMapper extends JhBaseMapper<PerfEvaluatorObviousScore> {

    /**
     * 获取绩效评估完成分数
     *
     * @param evaluationIdList 绩效方案
     * @return 获取绩效评估完成分数
     */
    List<PerfEvaluatorObviousScoreRespVo> countCompletedScore(@Param("evaluationIdList") List<Long> evaluationIdList);

    /**
     * 根据评估方案id获取增减分详情
     *
     * @param evaluationId 评估方案id
     * @return 增减分项信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfEvaluatorObviousScoreDetailRespVo> selectByEvaluationId(@Param("evaluationId") Long evaluationId);

    List<PerfEvaluatorObviousScoreDetailRespVo> selectByEvaluationIds(@Param("evaluationIdList") List<Long> evaluationIds);
}
