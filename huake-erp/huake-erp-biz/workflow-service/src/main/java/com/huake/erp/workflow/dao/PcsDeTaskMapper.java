package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsDeTaskMapper extends BaseMapper<PcsDeTask> {

    /**
     * 查询目标节点的所有源节点
     *
     * @param instId       流程实例ID
     * @param targetTaskId 目标节点ID
     * @return 节点集合
     */
    List<PcsDeTask> getSourceTasks(@Param("instId") Long instId, @Param("targetTaskId") Long targetTaskId);

    /**
     * 查询源节点的所有目标节点
     *
     * @param instId       流程实例ID
     * @param sourceTaskId 源节点ID
     * @return 节点集合
     */
    List<PcsDeTask> getTargetTasks(@Param("instId") Long instId, @Param("sourceTaskId") Long sourceTaskId);

    /**
     * 查询指定节点之后的所有节点(包含指定节点)
     *
     * @param instId 流程实例ID
     * @param taskId 节点实例ID
     * @return 节点实例集合
     */
    List<PcsDeTask> getAllAfter(@Param("instId") Long instId, @Param("taskId") Long taskId);


    /**
     * 查询指定节点的前一级用户节点
     *
     * @param instId 流程实例ID
     * @param taskId 节点实例ID
     * @return 节点实例集合
     */
    List<PcsDeTask> getPreUserTasks(@Param("instId") Long instId, @Param("taskId") Long taskId);


    /**
     * 查询指定节点的后一级用户节点
     *
     * @param instId 流程实例ID
     * @param taskId 节点实例ID
     * @return 节点实例集合
     */
    List<PcsDeTask> getNextUserTasks(@Param("instId") Long instId, @Param("taskId") Long taskId);

    /**
     * 查询流程实例的第一个用户节点
     *
     * @param instId 流程实例ID
     * @return 节点实例
     */
    PcsDeTask getFirstUserTask(@Param("instId") Long instId);

    /**
     * 查询流程实例的结束节点
     *
     * @param instId 流程实例ID
     * @return 节点实例
     */
    PcsDeTask getEndTask(@Param("instId") Long instId);
}

