package com.huake.erp.risk.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskWhitelistRole;
import com.huake.erp.risk.model.vo.resp.RiskWhitelistRoleRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 风控-例外白名单表-角色维度(RiskWhitelistRole)数据库访问层
 *
 * @author workbuddy
 * @since 2026-09-15
 */
@Mapper
public interface RiskWhitelistRoleMapper extends JhBaseMapper<RiskWhitelistRole> {

    /**
     * 查询指定角色集合在组织下启用中的豁免模块ID（含 0 表示全部模块）
     *
     * @param orgId   组织ID
     * @param roleIds 角色ID集合
     * @return 模块ID集合
     */
    List<Long> selectEnabledModuleIdsByRoles(@Param("orgId") Long orgId,
                                             @Param("roleIds") List<Long> roleIds);

    /**
     * 查询组织下所有启用中的角色白名单（角色/模块关系，供管理页展示）
     *
     * @param orgId 组织ID
     * @return 角色白名单记录
     */
    List<RiskWhitelistRole> selectEnabledByOrgId(@Param("orgId") Long orgId);

    /**
     * 查询组织下全部角色白名单明细（关联角色名、模块名，供管理页聚合展示）
     *
     * @param orgId 组织ID
     * @return 角色白名单明细行
     */
    List<RiskWhitelistRoleRespVo> selectRoleWhitelistRows(@Param("orgId") Long orgId);

    /**
     * 按组织+角色物理删除白名单（批量保存整体替换前调用，避免唯一索引撞键）
     *
     * @param orgId  组织ID
     * @param roleId 角色ID
     * @return 影响行数
     */
    int physicalDeleteByRoleId(@Param("orgId") Long orgId, @Param("roleId") Long roleId);

}