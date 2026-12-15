package com.huake.erp.hr.dao;

import com.huake.erp.hr.vo.req.EvaluationFunnelReqVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PerfEvaluationFunnelMapper {

    /**
     * 我的绩效评估
     *
     * @param paramVo 参数
     * @return 状态
     */
    List<String> getMyEvaluation(@Param("paramVo") EvaluationFunnelReqVo paramVo);

    /**
     * 待我评估的绩效评估
     *
     * @param paramVo 参数
     * @return 状态
     */
    List<String> getToBeEvaluation(@Param("paramVo") EvaluationFunnelReqVo paramVo);

    /**
     * 全部绩效评估
     *
     * @param paramVo 参数
     * @return 状态
     */
    @DataScope(tableAlias = "eval", tableColumn = "assessor_id")
    List<String> getEvaluation(@Param("paramVo") EvaluationFunnelReqVo paramVo);
}
