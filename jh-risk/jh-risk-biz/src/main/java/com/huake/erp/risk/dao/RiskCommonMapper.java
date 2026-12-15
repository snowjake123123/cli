package com.huake.erp.risk.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskModule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 风控-通用辅助查询Mapper
 * <p>承载跨表的轻量查询：默认通知接收人、用户部门快照、用户姓名等</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskCommonMapper extends JhBaseMapper<RiskModule> {

    /**
     * 查询组织内默认通知接收人（梯次未配置接收人时兜底：总经理角色用户）
     *
     * @param orgId 组织ID
     * @return 用户ID集合
     */
    List<Long> selectDefaultReceiverIds(@Param("orgId") Long orgId);

    /**
     * 查询用户所属部门快照
     *
     * @param userId 用户ID
     * @return deptId / deptName
     */
    Map<String, Object> selectUserDept(@Param("userId") Long userId);

    /**
     * 批量查询用户姓名
     *
     * @param userIds 用户ID集合
     * @return userId / realName
     */
    List<Map<String, Object>> selectUserNames(@Param("userIds") List<Long> userIds);

    /**
     * 批量查询用户邮箱地址
     *
     * @param userIds 用户ID集合
     * @return 邮箱地址集合（过滤空）
     */
    List<String> selectUserEmails(@Param("userIds") List<Long> userIds);

    /**
     * 查询用户拥有的角色ID集合
     *
     * @param userId 用户ID
     * @return 角色ID集合
     */
    List<Long> selectUserRoleIds(@Param("userId") Long userId);

    /**
     * 查询组织内「总经理」角色ID（精确匹配 role_name='总经理'，避免误命中副总经理）
     *
     * @param orgId 组织ID
     * @return 总经理角色ID，无则返回 null
     */
    Long selectGmRoleIdByOrgId(@Param("orgId") Long orgId);

    /**
     * 查询全部（或指定组织下）「总经理」角色，用于存量白名单迁移回填
     *
     * @param orgIds 组织ID集合，为空查询全部组织
     * @return orgId / gmRoleId 映射集合
     */
    List<Map<String, Object>> selectGmRoles(@Param("orgIds") List<Long> orgIds);

}
