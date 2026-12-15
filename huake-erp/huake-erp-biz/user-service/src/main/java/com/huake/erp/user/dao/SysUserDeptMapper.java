package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.vo.resp.SysDeptUserVo;
import com.huake.erp.user.vo.resp.SysUserAndDeptStrVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 针对表【sys_user_dept(用户的和部门关联表)】的数据库操作Mapper
 *
 * @author code-y
 * @since 2022-12-08
 */
@Mapper
public interface SysUserDeptMapper extends JhBaseMapper<SysUserDept> {

    /**
     * 添加用户和部门之间的关系
     *
     * @param userDeptList 用户部门集合对象
     * @return 是否成功
     */
    int insertUserDept(@Param("list") List<SysUserDept> userDeptList);

    /**
     * 删除用户和部门的关联
     *
     * @param userId 用户id
     * @param orgIds 组织ids
     * @return 是否成功
     */
    int deleteUserDept(@Param("userId") Long userId, @Param("orgIds") List<Long> orgIds);

    /**
     * 删除用户和部门的关联
     *
     * @param userIds 用户id
     * @param orgIds  组织ids
     * @return 是否成功
     */
    int deleteUsersDept(@Param("userIds") List<Long> userIds, @Param("orgIds") List<Long> orgIds);

    /**
     * 根据用户id获取部门
     *
     * @param userIds 用户id集合
     * @return 部门集合
     */
    Set<SysDept> getDeptByUserIds(@Param("userIds") Set<Long> userIds);

    /**
     * 查询组织下所有人员部门关联信息
     *
     * @param orgId 组织ID
     * @return 组织下所有人员部门关联信息
     */
    List<SysUserDept> getUsersByOrgId(@Param("orgId") Long orgId);

    @DataScope(tableAlias = "su", tableColumn = "user_id")
    List<SysUserAndDeptStrVo> getAuthUserDeptInfos(@Param("orgId") Long orgId, @Param("condition") PermissionParamVo paramVo);

    List<SysUserAndDeptStrVo> getUserDeptInfos(@Param("orgId") Long orgId, @Param("userIds") Set<Long> userIds);

    /**
     * 查询部门下所有用户ids
     *
     * @param deptIds 部门ids
     * @return 用户ids
     */
    Set<Long> getUserIdsByDeptIds(@Param("deptIds") Set<Long> deptIds);

    List<SysUser> getUsersByDeptIds(@Param("idList") List<Long> idList);

    List<SysDeptUserVo> getUserDeptByUserIds(@Param("orgId") Long orgId,
                                             @Param("userIds") Set<Long> userIds);

    /**
     * 添加用户和部门之间的关系
     *
     * @param userDeptList 用户部门集合对象
     * @return 是否成功
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsertUserDept(@Param("list") List<SysUserDept> userDeptList);

    List<DownListVo> getUserDeptStrByUserIds(@Param("userIds") Set<Long> userIds, @Param("orgId") Long orgId);
}
