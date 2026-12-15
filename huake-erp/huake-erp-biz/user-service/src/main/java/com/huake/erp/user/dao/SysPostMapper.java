package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.hr.entity.scheme.PerfSchemeExamCandidate;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.vo.req.SysPostFindUserReqVo;
import com.huake.erp.user.vo.req.SysPostReqVo;
import com.huake.erp.user.vo.resp.OrgTreeNode;
import com.huake.erp.user.vo.resp.SysPostUserRespVo;
import com.huake.erp.user.vo.resp.SysPostVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 岗位表(SysPost)表数据库访问层
 *
 * @author sunxk
 * @since 2022-12-26
 */
@Mapper
public interface SysPostMapper extends JhBaseMapper<SysPost> {

    /**
     * 查询分页数据
     *
     * @param page 分页对象
     * @return 对象列表
     */
    Page<SysPostVo> getList(Page<SysPostVo> page, @Param("post") SysPostReqVo reqVo);

    /**
     * 查询分页数据
     *
     * @param reqVo 查询条件
     * @return 对象列表
     */
    List<SysPostVo> getList(@Param("post") SysPostReqVo reqVo);


    /**
     * 通过ID查询单条数据
     *
     * @param postId 岗位id
     * @return obj
     */
    SysPostVo queryById(@Param("postId") Long postId);

    /**
     * 查询岗位组织树
     *
     * @return 岗位组织树
     */
    List<OrgTreeNode> postTree();

    /**
     * 查询岗位组织树
     *
     * @param orgId 组织id
     * @return 岗位组织树
     */
    List<OrgTreeNode> selectPosts(@Param("orgId") Long orgId);

    /**
     * 获取岗位下所有用户信息
     */
    List<SysUser> getUserByPostIds(@Param("postIds") Collection<Long> postIds);

    List<Long> getPostIdByUserIds(@Param("ids") List<Long> ids);

    /**
     * 获取岗位下所有用户信息 无租户id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getUserByPostIdsNoTenantId(@Param("postIds") List<Long> postIds);

    /**
     * 获取岗位下所有用户信息 无租户id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysPostUserRespVo> getPostAndUserByPostIdsIgnoreOrgId(@Param("postIds") List<Long> postIds);

    List<SysPost> getPostByUserIds(@Param("userIds") List<Long> userIds);

    @InterceptorIgnore(tenantLine = "true")
    List<PerfSchemeExamCandidate> getAllEmployeeByPostIds(@Param("postIds") List<Long> postIds);

    List<DeptIdName> deptFunnel(@Param("post") SysPostReqVo reqVo);

    List<SysPost> getAllPostByIds(@Param("postIds") List<Long> postIds);

    Page<SysPostVo> getHrPage(Page<SysPostVo> page, @Param("post") SysPostReqVo reqVo);

    Page<DownListVo> funnelParentPostId(Page<DownListVo> page, @Param("post") SysPostReqVo reqVo);

    Page<DownListVo> funnelCreateBy(Page<DownListVo> page, @Param("post") SysPostReqVo reqVo);

    List<Long> selectPostIds(@Param("post") SysPostReqVo reqVo);

    List<DownListVo> batchGetLevelNames(@Param("ids") List<Long> ids);

    List<SysPost> findByDept(@Param("deptIdList") List<Long> deptIdList, @Param("orgId") Long orgId);

    List<SysUser> findUserByPost(@Param("postIdList") List<Long> postIdList, @Param("orgId") Long orgId);

    /**
     * 按部门+岗位查询用户（并且关系过滤）
     *
     * @param reqVo 岗位ID集合 + 可选部门ID集合
     * @param orgId 组织ID
     * @return 用户列表
     */
    List<SysUser> findUserByPostAndDept(@Param("reqVo") SysPostFindUserReqVo reqVo, @Param("orgId") Long orgId);

}


