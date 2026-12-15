package com.huake.erp.risk.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.vo.req.RiskModuleReqVo;
import com.huake.erp.risk.model.vo.resp.RiskModuleRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 风控-受控模块表(RiskModule)数据库访问层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskModuleMapper extends JhBaseMapper<RiskModule> {

    /**
     * 受控模块分页查询（关联菜单信息与配置计数）
     *
     * @param page 分页对象
     * @param vo   查询条件
     * @return 分页结果
     */
    Page<RiskModuleRespVo> selectModulePage(Page<RiskModuleRespVo> page, @Param("vo") RiskModuleReqVo vo);

    /**
     * 受控模块列表查询（不分页，用于矩阵列头与下拉）
     *
     * @param vo 查询条件
     * @return 模块列表
     */
    List<RiskModuleRespVo> selectModuleList(@Param("vo") RiskModuleReqVo vo);

    /**
     * 查询启用中的受控模块（缓存加载用，default_limit=0 亦返回，由业务侧短路）
     *
     * @param orgId 组织ID，仅查该组织的受控模块
     * @return 模块列表
     */
    List<RiskModule> selectEnabledModules(@Param("orgId") Long orgId);

}
