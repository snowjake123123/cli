package com.huake.erp.follower.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.follower.entity.FollowerConfigUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 跟单人员清单Mapper接口
 *
 * @author system
 * @since 2026-04-10
 */
@Mapper
public interface FollowerConfigUserMapper extends BaseMapper<FollowerConfigUser> {

    /**
     * 根据配置ID查询人员列表
     *
     * @param configId 配置ID
     * @return 人员列表
     */
    List<FollowerConfigUser> selectByConfigId(@Param("configId") Long configId);

    /**
     * 批量插入
     *
     * @param list 人员列表
     * @return 影响行数
     */
    int batchInsert(@Param("list") List<FollowerConfigUser> list);

    /**
     * 根据配置ID删除
     *
     * @param configId 配置ID
     * @return 影响行数
     */
    int deleteByConfigId(@Param("configId") Long configId);
}
