package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsReModelBpmn;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsReModelBpmnMapper extends BaseMapper<PcsReModelBpmn> {

    /**
     * 根据模型ID查询
     *
     * @param id 模型id
     * @return 模型bpmn
     */
    @InterceptorIgnore(tenantLine = "true")
    PcsReModelBpmn selectByModelId(Long id);
}

