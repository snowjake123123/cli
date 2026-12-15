package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsDeVariableMapper extends BaseMapper<PcsDeVariable> {

    /**
     * 查询节点路由条件
     *
     * @param instId   流程实例ID
     * @param sourceId 源节点ID
     * @param targetId 目标节点ID
     * @return 路由变量集合
     */
    List<PcsDeVariable> listForTransition(@Param("instId") Long instId,
                                          @Param("sourceId") Long sourceId,
                                          @Param("targetId") Long targetId);

    /**
     * 查询指定实例的所有路由条件
     *
     * @param instId 流程实例ID
     * @return 路由变量集合
     */
    List<PcsDeVariable> listForAllTransitions(@Param("instId") Long instId);
}

