package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsHiTask;
import com.huake.erp.model.workflow.vo.dto.PcsTaskVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsHiTaskMapper extends BaseMapper<PcsHiTask> {

    /**
     * 查询当前流程所有节点-含bpmnId
     *
     * @param executionId 流程执行实例ID
     * @return 节点集合
     */
    List<PcsTaskVo> getAllTasksWithBpmnId(@Param("executionId") Long executionId);
}

