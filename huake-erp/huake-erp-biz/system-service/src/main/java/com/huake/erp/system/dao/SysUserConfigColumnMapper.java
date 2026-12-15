package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysUserConfigColumn;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 用户个性化设置-列配置
 *
 * @author wangkai
 * @since 2023-07-26
 */
@Mapper
public interface SysUserConfigColumnMapper extends BaseMapper<SysUserConfigColumn> {
    /**
     * 查询用户的字段权限配置
     *
     * @param orgId      组织ID
     * @param menuId     菜单ID
     * @param userId     用户ID
     * @param roleIdList 角色ID集合
     * @param roleSize   角色数量
     * @return 字段权限配置
     */
    List<SysUserConfigColumn> listUserConfig(@Param("orgId") Long orgId,
                                             @Param("menuId") Long menuId,
                                             @Param("userId") Long userId,
                                             @Param("roleIdList") Set<Long> roleIdList,
                                             @Param("roleSize") Integer roleSize);

    int batchInsertOrUpdate(@Param("list") List<SysUserConfigColumn> list);
}
