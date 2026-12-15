package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.model.SysTenant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 租户信息表(SysTenant)表数据库访问层
 *
 * @author sunxk
 * @since 2023-01-04
 */
@Mapper
public interface SysTenantMapper extends JhBaseMapper<SysTenant> {

    /**
     * 获取所有租户id (定时任务使用)
     *
     * @return 租户id信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getAllTenantId();

    Long getPvId(@Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    SysTenant findTenantByAccount(@Param("account") String account);

    /**
     * 获取租户用户阈值
     *
     * @param tenantId 租户id
     * @return 用户阈值
     */
    int getTenantUserThresholds(@Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    SysTenant getTenantById(@Param("tenantId") Long tenantId);

    /**
     * 获取所有租户id (定时任务使用)
     *
     * @return 租户id信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysTenant> getAllNormalTenant();
}

