package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysInviteLink;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysInviteLinkMapper extends BaseMapper<SysInviteLink> {

    /**
     * 根据ID查询邀请链接
     *
     * @param id 主键ID
     * @return 邀请链接实体
     */
    @InterceptorIgnore(tenantLine = "true")
    SysInviteLink selectById(Long id);

    /**
     * 根据类型查询邀请链接
     *
     * @param type 类型:1-二维码 2-链接
     * @return 邀请链接列表
     */
    SysInviteLink getValidInviteLinksByType(@Param("type") Integer type, @Param("userId") Long userId, @Param("orgId") Long orgId);

    /**
     * 根据组织ID查询邀请链接
     *
     * @param orgId 组织ID
     * @return 邀请链接列表
     */
    List<SysInviteLink> selectByOrgId(Long orgId);

    /**
     * 根据租户ID查询邀请链接
     *
     * @param tenantId 租户ID
     * @return 邀请链接列表
     */
    List<SysInviteLink> selectByTenantId(Long tenantId);

    /**
     * 查询所有未删除的邀请链接
     *
     * @return 邀请链接列表
     */
    List<SysInviteLink> selectAllValid();

    /**
     * 更新邀请链接信息
     *
     * @param sysInviteLink 邀请链接实体
     * @return 影响行数
     */
    int update(SysInviteLink sysInviteLink);

    /**
     * 根据ID删除邀请链接(逻辑删除)
     *
     * @param id 主键ID
     * @return 影响行数
     */
    int deleteById(Long id);

    /**
     * 批量更新删除状态
     *
     * @param params 包含ids和deleteFlag的参数Map
     * @return 影响行数
     */
    int batchUpdateDeleteFlag(Map<String, Object> params);
}
    