package com.huake.erp.follower.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.follower.entity.FollowerConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 跟单配置Mapper接口
 *
 * @author system
 * @since 2026-04-10
 */
@Mapper
public interface FollowerConfigMapper extends BaseMapper<FollowerConfig> {

    /**
     * 根据组织ID获取配置（兼容旧调用，默认取内销配置）
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 配置信息
     */
    FollowerConfig selectByOrgId(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 根据组织ID和订单类型获取配置
     *
     * @param orgId     组织ID
     * @param tenantId  租户ID
     * @param orderType 订单类型：1-内销，2-出口
     * @return 配置信息
     */
    FollowerConfig selectByOrgIdAndOrderType(@Param("orgId") Long orgId,
                                              @Param("tenantId") Long tenantId,
                                              @Param("orderType") Integer orderType);

    /**
     * 乐观锁更新配置
     *
     * @param config 配置信息
     * @return 影响行数
     */
    int updateByIdWithVersion(@Param("config") FollowerConfig config);
}
