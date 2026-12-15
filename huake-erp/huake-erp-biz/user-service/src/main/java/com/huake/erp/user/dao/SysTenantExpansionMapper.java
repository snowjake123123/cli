package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.TableCapacity;
import com.huake.erp.user.entity.SysTenantExpansion;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 租户信息表(SysTenantExpansion)表数据库访问层
 *
 * @author zhangfan
 * @since 2024-04-20
 */
@Mapper
public interface SysTenantExpansionMapper extends JhBaseMapper<SysTenantExpansion> {

    /**
     * 查询单条
     *
     * @param tenantId 租户id
     * @return 查询结果
     */
    SysTenantExpansion getById(@Param("tenantId") Long tenantId);


    /**
     * 根据租户id查询租户下的用户信息
     *
     * @param tenantId 租户id
     * @return 用户信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysUser> getUserByTenantId(@Param("tenantId") Long tenantId);

    /**
     * 修改已使用容量
     *
     * @param expansions 修改信息
     * @return 是否成功
     */
    @InterceptorIgnore(tenantLine = "true")
    void batchUpdateUsedCapacity(@Param("expansions") List<SysTenantExpansion> expansions);

    @InterceptorIgnore(tenantLine = "true")
    SysTenantExpansion selectUsedCapacityByTenantId(@Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    List<String> getTableNamesHasTenantId(@Param("schemaName") String schemaName);

    @InterceptorIgnore(tenantLine = "true")
    List<TableCapacity> getTableCapacity(@Param("schemaName") String schemaName, @Param("tableNames") List<String> tableNames);

    @InterceptorIgnore(tenantLine = "true")
    @MapKey("tenant_id")
    List<Map<String, Object>> getSingleTableRows(@Param("tableName") String tableName);

    @InterceptorIgnore(tenantLine = "true")
    @MapKey("tenant_id")
    List<Map<String, Object>> staticsFileSize();

    @InterceptorIgnore(tenantLine = "true")
    List<SysTenantExpansion> getTenantInitCapacityList();

    /**
     * 查询租户的智能沟通最大账号数配额
     *
     * @param tenantId    租户ID
     * @param accountType 账号类型
     * @return 最大账号数，未开通返回null
     */
    Integer getChatQuotaMaxCount(@Param("tenantId") Long tenantId, @Param("accountType") String accountType);

    /**
     * 查询租户的所有智能沟通账号配额列表
     *
     * @param tenantId 租户ID
     * @return 账号配额列表
     */
    @MapKey("account_type")
    List<Map<String, Object>> getChatQuotaList(@Param("tenantId") Long tenantId);

    /**
     * 根据到期日期查询租户列表
     *
     * @param expirationDate 到期日期
     * @return 租户列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysTenantExpansion> getTenantsByExpirationDate(@Param("expirationDate") Date expirationDate);
}
