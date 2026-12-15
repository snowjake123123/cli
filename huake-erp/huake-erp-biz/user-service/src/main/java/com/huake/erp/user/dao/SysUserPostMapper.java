package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserPost;
import com.huake.erp.user.vo.resp.SysUserPostVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2022-12-26
 */
@Mapper
public interface SysUserPostMapper extends JhBaseMapper<SysUserPost> {

    /**
     * 删除用户与岗位关联
     *
     * @param userId 用户ID
     * @param orgIds 组织ids
     * @return int
     */
    int deleteUserPost(@Param("userId") Long userId, @Param("orgIds") List<Long> orgIds);

    /**
     * 批量删除用户与岗位关联
     *
     * @param userIds 用户id
     * @param orgIds  组织id
     * @return 删除的数据
     */
    int deleteUsersPost(@Param("userIds") List<Long> userIds, @Param("orgIds") List<Long> orgIds);

    /**
     * 新增用户与岗位关联
     *
     * @param userPosts
     * @return int
     */
    int insertUserPost(@Param("list") List<SysUserPost> userPosts);

    Set<SysPost> getPostByUserIds(@Param("userIds") Set<Long> userIds);

    List<SysUserPostVo> getUserPostByUserIds(@Param("userIds") Set<Long> userIds);

    @InterceptorIgnore(tenantLine = "true")
    int batchInsertUserPost(@Param("list") List<SysUserPost> userPosts);

    List<SysUser> getUsersByPostIds(@Param("idList") List<Long> idList);
}




