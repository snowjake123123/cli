package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttAdmin;
import com.huake.erp.hr.vo.resp.attendance.HrAttAdminRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政考勤管理员 Mapper。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Mapper
public interface HrAttAdminMapper extends BaseMapper<HrAttAdmin> {

    /**
     * 判断用户是否在指定组织的考勤管理员名单中。
     *
     * @param orgId 当前组织ID
     * @param userId 当前用户ID
     * @return 是否为考勤管理员
     */
    boolean existsAdmin(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 查询组织内全部考勤管理员（join sys_user 取实时姓名与账号状态）。
     *
     * @param orgId 组织ID
     * @return 管理员列表
     */
    List<HrAttAdminRespVo> selectAdminList(@Param("orgId") Long orgId);

    /**
     * 按用户ID集合查询账号状态与姓名（保存前校验禁用用）。
     *
     * @param orgId   组织ID
     * @param userIds 用户ID列表
     * @return 用户信息列表
     */
    List<HrAttAdminRespVo> selectUserStatus(@Param("orgId") Long orgId,
                                            @Param("userIds") List<Long> userIds);

    /**
     * 删除组织内全部管理员（整体替换前调用）。
     *
     * @param orgId 组织ID
     * @return 删除条数
     */
    int deleteByOrgId(@Param("orgId") Long orgId);

    /**
     * 查询用户ID集合中拥有当前组织总经理角色的用户ID（快捷授权/撤权跳过总经理，PRD 3.1.4.1）。
     *
     * @param orgId    组织ID
     * @param roleType 总经理角色类型编码
     * @param userIds  用户ID列表
     * @return 总经理用户ID列表
     */
    List<Long> selectGeneralManagerUserIds(@Param("orgId") Long orgId,
                                           @Param("roleType") Integer roleType,
                                           @Param("userIds") List<Long> userIds);
}
