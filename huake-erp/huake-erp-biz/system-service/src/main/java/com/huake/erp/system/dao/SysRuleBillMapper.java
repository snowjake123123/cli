package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.vo.resp.SysModuleBillVo;
import com.huake.erp.model.system.vo.resp.SysRuleBillForCode;
import com.huake.erp.model.system.vo.resp.SysRuleModuleMenuResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统单据表配置(SysRuleBill)表数据库访问层
 *
 * @author wangkai
 * @since 2023-03-15
 */
@Mapper
public interface SysRuleBillMapper extends JhBaseMapper<SysRuleBill> {

    /**
     * 查询系统单据列表 - 含子单据
     *
     * @param moduleId 模块ID
     * @return 系统单据
     */
    Page<SysRuleBill> listAll(@Param("moduleId") Long moduleId, Page<SysRuleBill> page);


    /**
     * 查询模块下的所有菜单
     *
     * @param moduleId 模块ID
     * @return 返回菜单
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysRuleModuleMenuResp> listMenuForModule(@Param("moduleId") Long moduleId);

    /**
     * 根据菜单ID查询系统单据
     *
     * @param menuId 菜单ID
     * @return 返回菜单
     */
    @InterceptorIgnore(tenantLine = "true")
    SysRuleBill getByMenuId(@Param("menuId") Long menuId);

    /**
     * 系统模块-系统单据 树结构
     *
     * @param isApproveEnable  可否配置流程 true-是 false-否, null=不限
     * @param isCodeRuleEnable 可否配置编码规则 true-是 false-否, null=不限
     * @param isPrintEnable    可否配置打印模板 true-是 false-否, null=不限
     * @param pvId             版本ID
     * @param tenantId         租户ID
     * @return #SysRuleBill
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysModuleBillVo> moduleBillTree(@Param("isApproveEnable") Boolean isApproveEnable,
                                         @Param("isCodeRuleEnable") Boolean isCodeRuleEnable,
                                         @Param("isPrintEnable") Boolean isPrintEnable,
                                         @Param("pvId") Long pvId,
                                         @Param("tenantId") Long tenantId);


    /**
     * 查询模块下编码规则可绑定的系统单据
     *
     * @param moduleId 模块ID
     * @param tenantId 租户ID
     * @param pvId
     * @return list
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysRuleBillForCode> listBillForCode(@Param("moduleId") Long moduleId,
                                             @Param("orgId") Long orgId,
                                             @Param("tenantId") Long tenantId,
                                             @Param("pvId") Long pvId);


    /**
     * 系统模块-系统单据 树结构
     *
     * @param tenantId 租户id
     * @param pvId     版本id
     * @return 单据字段配置
     */
    List<SysModuleBillVo> systemDocuments(@Param("tenantId") Long tenantId,
                                          @Param("pvId") Long pvId);

}

