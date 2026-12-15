package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.vo.req.PcsTodoListReq;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsHiExecutionFunnelMapper extends BaseMapper<PcsHiExecution> {


    /**
     * 查询审批的单据类型
     *
     * @param req 查询条件
     * @return 单据类型
     */
    List<Integer> listTodo(PcsTodoListReq req);
}

