package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.workflow.entity.PcsFlowParamSetting;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 针对表【pcs_flow_param_setting(流程参数配置表)】的数据库操作Mapper
 *
 * @author wangkai
 * @since 2023-02-24
 */
@Mapper
public interface PcsFlowParamSettingMapper extends BaseMapper<PcsFlowParamSetting> {

    PcsFlowParamSetting getByOrgId(@Param("orgId") Long orgId);
}

