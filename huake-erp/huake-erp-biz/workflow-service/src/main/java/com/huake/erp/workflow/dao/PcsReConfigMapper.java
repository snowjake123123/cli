package com.huake.erp.workflow.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.workflow.entity.PcsReConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 单据流程审核开关(PcsReConfig)表数据库访问层
 *
 * @author wangkai
 * @since 2023-08-30
 */
@Mapper
public interface PcsReConfigMapper extends BaseMapper<PcsReConfig> {

    /**
     * 查询模块下所有开启流程的单据
     *
     * @param moduleId 模块ID
     * @return SysRuleBill list
     */
    List<SysRuleBill> listForModule(Long moduleId);


    /**
     * 根据菜单ID查询
     *
     * @param menuId   菜单ID
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return entity
     */
    Boolean getApproveForMenuId(@Param("menuId") Long menuId,
                                @Param("orgId") Long orgId,
                                @Param("tenantId") Long tenantId);

    /**
     * 根据流程模型ID查询
     *
     * @param modelId 模型ID
     * @param orgId   组织id
     * @return entity
     */
    @InterceptorIgnore(tenantLine = "true")
    Boolean getApproveForModelId(@Param("modelId") Long modelId,
                                 @Param("orgId") Long orgId);

}

