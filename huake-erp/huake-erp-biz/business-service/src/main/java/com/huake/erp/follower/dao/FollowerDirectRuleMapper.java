package com.huake.erp.follower.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.follower.entity.FollowerDirectRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 定向分配规则Mapper接口
 *
 * @author system
 * @since 2026-04-10
 */
@Mapper
public interface FollowerDirectRuleMapper extends BaseMapper<FollowerDirectRule> {

    /**
     * 根据配置ID查询规则列表
     *
     * @param configId 配置ID
     * @return 规则列表
     */
    List<FollowerDirectRule> selectByConfigId(@Param("configId") Long configId);

    /**
     * 批量插入
     *
     * @param list 规则列表
     * @return 影响行数
     */
    int batchInsert(@Param("list") List<FollowerDirectRule> list);

    /**
     * 根据配置ID删除
     *
     * @param configId 配置ID
     * @return 影响行数
     */
    int deleteByConfigId(@Param("configId") Long configId);
}
