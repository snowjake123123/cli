package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysUserMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 用户和菜单关联表(SysUserMenu)表数据库访问层
 *
 * @author sunxk
 * @since 2023-12-11
 */
@Mapper
public interface SysUserMenuMapper extends BaseMapper<SysUserMenu> {


    /**
     * 批量新增数据
     *
     * @param userMenus List
     * @return 影响行数
     */
    int batchInsert(@Param("userMenus") Collection<SysUserMenu> userMenus);

    /**
     * 删除用户自定义菜单
     *
     * @param userId 主键
     * @param orgIds 组织ids
     * @return 实例对象
     */
    int deleteByUserIdAndOrgId(@Param("userId") Long userId, @Param("orgIds") List<Long> orgIds);

    /**
     * 删除用户自定义菜单
     *
     * @param userIds 主键
     * @param orgIds  组织ids
     * @return 实例对象
     */
    void deleteByUserIdsAndOrgId(@Param("userIds") List<Long> userIds, @Param("orgIds") List<Long> orgIds);

    /**
     * 查询分页数据
     *
     * @param sysUserMenu 查询条件
     * @return 对象列表
     */
    List<SysUserMenu> getList(SysUserMenu sysUserMenu);


}

