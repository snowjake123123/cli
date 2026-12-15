package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.entity.SysPostDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 岗位-部门-关联表
 *
 * @author xiaokang
 * @since 2023-12-19
 */
@Mapper
public interface SysPostDeptMapper extends BaseMapper<SysPostDept> {

    /**
     * 添加岗位-部门之间的关系
     *
     * @param postDepts 岗位-部门集合对象
     * @return 是否成功
     */
    int insertPostDept(@Param("list") List<SysPostDept> postDepts);

    /**
     * 删除岗位和部门的关联
     *
     * @param postIds 岗位ids
     * @return 是否成功
     */
    int deletePostDept(@Param("postIds") List<Long> postIds);

    /**
     * 根据岗位id获取部门
     *
     * @param postIds 岗位ids
     * @return 部门集合
     */
    Set<SysDept> getDeptByPostIds(@Param("postIds") Set<Long> postIds);

    /**
     * 根据部门ids获取岗位
     *
     * @param deptIds 部门ids
     * @return 部门集合
     */
    Set<SysDept> getDeptByDeptIds(@Param("deptIds") Set<Long> deptIds);

    List<SysPost> getPostByDeptIds(@Param("idList") List<Long> idList);

    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> getPostByDeptNoTenant(@Param("deptId") Long deptId);
}
