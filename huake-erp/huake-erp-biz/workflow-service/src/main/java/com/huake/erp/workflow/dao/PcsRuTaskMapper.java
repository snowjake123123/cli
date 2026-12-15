package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsRuTask;
import com.huake.erp.model.workflow.vo.dto.PcsTaskVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsRuTaskMapper extends BaseMapper<PcsRuTask> {

    /**
     * 查询目标节点的所有源节点
     *
     * @param instId       流程实例ID
     * @param targetTaskId 目标节点ID
     * @return 节点
     */
    List<PcsRuTask> getSourceTasks(@Param("executionId") Long executionId,
                                   @Param("instId") Long instId,
                                   @Param("targetTaskId") Long targetTaskId);


    /**
     * 查询当前流程所有节点-含bpmnId
     *
     * @param executionId 流程执行实例ID
     * @return 节点
     */
    List<PcsTaskVo> getAllTasksWithBpmnId(@Param("executionId") Long executionId);


}

