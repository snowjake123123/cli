package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import com.huake.erp.model.base.model.node.TreeNode;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.vo.resp.app.SysAppDeptRespVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.vo.req.SysDeptReqVo;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysDeptUserRespVo;
import com.huake.erp.user.vo.resp.SysDeptVo;
import com.huake.erp.user.vo.resp.SysPostDeptDataVo;
import com.huake.erp.user.vo.resp.SysUserDeptDataVo;
import com.huake.erp.user.vo.resp.SysUserDeptPostRespVo;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 针对表【sys_dept(部门的表)】的数据库操作Mapper
 *
 * @author admin
 * @since 2022-10-31
 */
@Mapper
public interface SysDeptMapper extends JhBaseMapper<SysDept> {

    /**
     * 查询部门分页列表
     *
     * @param page      分页条件
     * @param deptReqVo 查询条件
     * @return #{@link SysDeptVo}
     */
    Page<SysDeptVo> selectDeptList(Page<SysDeptVo> page, @Param("dept") SysDeptReqVo deptReqVo);

    /**
     * 查询部门列表
     *
     * @param deptReqVo 查询条件
     * @return #{@link SysDeptVo}
     */
    List<SysDeptVo> selectDeptList(@Param("dept") SysDeptReqVo deptReqVo);

    /**
     * 更新部门状态
     *
     * @param idList 部门ids
     * @return int
     */
    int updateDeptStatus(@Param("deptIds") List<Long> idList);

    /**
     * 查询部门树
     *
     * @param orgId 组织ID，可选；传 null 返回全部组织的部门树
     * @return deptTree
     */
    List<OrgTreeNode> deptTree(@Param("orgId") Long orgId);

    /**
     * 查询部门人数
     *
     * @return count
     */
    List<TreeNode> selectDeptUserCount();


    /**
     * 查询部门信息
     *
     * @param deptId 部门id
     * @return obj
     */
    SysDeptVo getDeptById(@Param("deptId") Long deptId);

    /**
     * 根据父级部门查询所属子部门信息
     *
     * @param userId   用户id
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 查询所有子部门(子部门下管辖的子部门会一并查询出来)
     */
    List<SysDept> selectChildDeptByUserId(@Param("userId") Long userId,
                                          @Param("tenantId") Long tenantId,
                                          @Param("orgId") Long orgId);

    /**
     * 获取当前用户所属部门
     *
     * @param orgId      组织id
     * @param userId     用户id
     * @param deptStatus 部门状态
     * @return 用户所属部门
     */
    List<SysDept> getOwnerDept(@Param("orgId") Long orgId,
                               @Param("userId") Long userId, @Param("deptStatus") Integer deptStatus);

    /**
     * 获取当前用户所属部门
     *
     * @param orgId      组织id
     * @param userIds    用户id
     * @param deptStatus 部门状态
     * @return 用户所属部门
     */
    List<SysDept> getOwnersDept(@Param("orgId") Long orgId,
                                @Param("userIds") List<Long> userIds,
                                @Param("deptStatus") Integer deptStatus);

    /**
     * 根据用户信息 获取用户所属团队信息
     *
     * @param orgId   组织id
     * @param userIds 用户id集合
     * @return 用户所属团队信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUserDeptRespVo> getUserDeptByUserIds(@Param("orgId") Long orgId, @Param("userIds") Set<Long> userIds);

    /**
     * 获取当前用户所属部门的所有人员id
     *
     * @param orgId  组织id
     * @param userId 用户id
     * @return 用户所属部门
     */
    List<Long> getUserIdsOwnerDept(@Param("orgId") Long orgId, @Param("userId") Long userId);

    /**
     * 根据部门id集合获取父节点信息
     *
     * @param deptIds 部门id集合
     * @return 部门以及父部门信息
     */
    List<SysDept> selectParentDept(@Param("deptIds") List<Long> deptIds);

    /**
     * 根据部门id集合获取子节点信息
     *
     * @param deptIds 部门id集合
     * @return 部门以及父部门信息
     */
    List<SysDept> selectChildDept(@Param("deptIds") List<Long> deptIds);

    /**
     * 获取最大排序方式
     *
     * @param parentId 父节点
     * @param orgId    当前组织
     * @return 父节点下的最大排序
     */
    Integer getMaxSort(@Param("parentId") Long parentId, @Param("orgId") Long orgId);

    List<SysDeptListVo> getDeptListByIds(@Param("deptIds") Collection<Long> deptIds);

    List<SysDeptListVo> getOrgDeptListVo(@Param("orgId") Long orgId);

    /**
     * app端邮件获取部门集合
     *
     * @return 部门集合
     */
    List<SysAppDeptRespVo> listAppAllDept(@Param("orgId") Long orgId);

    /**
     * 查询当前租户下用户加部门信息
     *
     * @param orgId 公司id
     * @return 用户加部门信息
     */
    List<SysUserDeptDataVo> listUserByOrgId(@Param("orgId") Long orgId);

    /**
     * 查询当前租户下用户信息（附带查询出部门和岗位信息）
     *
     * @param orgId 公司id
     * @return 用户加部门信息
     */
    List<SysUserDeptDataVo> listUserByOrgIdForHr(@Param("orgId") Long orgId);

    /**
     * 查询当前租户下岗位加部门信息
     *
     * @param orgId 租户id
     * @return 岗位加部门信息
     */
    List<SysPostDeptDataVo> listPostByOrgId(@Param("orgId") Long orgId);

    /**
     * 查询当前租户下岗位加部门信息（已删除）
     *
     * @param orgId 租户id
     * @return 岗位加部门信息
     */
    List<SysPostDeptDataVo> deletedListPostByOrgId(@Param("orgId") Long orgId);


    /**
     * 根据部门id获取部门的负责人以及人员所在的岗位信息(人员必须在岗位中存在 且 岗位所属本部门为当前部门)
     *
     * @param deptIdList 部门id集合
     * @return 部门负责人以及人员所在的岗位信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUserDeptPostRespVo> getDeptLeaderPostByDeptIdsIgnoreOrgId(@Param("deptIdList") List<Long> deptIdList);

    /**
     * 根据部门id获取部门的负责人
     *
     * @param deptIdList 部门id集合
     * @return 部门负责人
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUserDeptPostRespVo> getDeptLeaderByDeptIdsIgnoreOrgId(@Param("deptIdList") List<Long> deptIdList);

    /**
     * 根据部门获取部门及部门人员信息
     *
     * @param deptIdList 部门集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysDeptUserRespVo> getDeptAndUserByDeptIdsIgnoreOrgId(@Param("deptIdList") List<Long> deptIdList);

    /**
     * 根据部门id获取启用的部门
     *
     * @param deptIdList 部门id集合
     * @return 启用的部门
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysDept> getEnableDeptByDeptIds(@Param("deptIdList") List<Long> deptIdList);

    /**
     * 获取部门负责人信息
     *
     * @param deptIds 部门id
     * @return 部门负责人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<PerfSchemeExamCandidate> getDeptHeadById(@Param("deptIds") List<Long> deptIds);

    /**
     * 获取当前用户所属部门
     *
     * @param orgId 组织id
     * @return 用户所属部门
     */
    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> getDeptNoTenantByOrgId(@Param("orgId") Long orgId);

    List<UserIdName> personFunnel(@Param("dept") SysDeptReqVo deptReqVo);

    List<DeptIdName> superiorDeptFunnel(@Param("dept") SysDeptReqVo deptReqVo);

    List<DownListVo> getAllChildrenDepts(@Param("deptId") Long deptId, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> getAllChildrenDeptIds(@Param("deptId") Long deptId, @Param("orgId") Long orgId);

    List<TreeNode> getDeptTreeByDeptIds(@Param("deptIds") List<Long> deptIds);

    List<SysDept> selectDeletedDept(@Param("orgId") Long orgId);
}




