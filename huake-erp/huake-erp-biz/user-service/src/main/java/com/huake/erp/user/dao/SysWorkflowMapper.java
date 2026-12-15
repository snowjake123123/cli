package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsReConfig;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.entity.PcsReModelBpmn;
import com.huake.erp.model.workflow.vo.dto.PcsReModelVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-08-15
 */
@Mapper
public interface SysWorkflowMapper extends BaseMapper<PcsReModel> {

    /**
     * 查询内置流程
     *
     * @return entity list
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PcsReModelVo> getBuiltInModels();

    /**
     * 批量新增
     *
     * @param modelList 流程模型list
     * @return count
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsertModel(@Param("modelList") List<PcsReModel> modelList);

    /**
     * 批量新增
     *
     * @param bpmnList 流程模型Bpmn list
     * @return count
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsertBpmn(@Param("bpmnList") List<PcsReModelBpmn> bpmnList);

    /**
     * 批量新增
     *
     * @param configList 流程开关list
     * @return count
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsertConfig(@Param("configList") List<PcsReConfig> configList);
}
