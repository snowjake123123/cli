package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.internal.ai.AiTenantBriefVo;
import com.huake.erp.user.internal.ai.AiTenantPageReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 企业名单查询（sys_tenant + sys_tenant_expansion，两表都不受租户拦截）。
 * 注意 sys_tenant.is_enabled 取值是反的：0 启用、1 禁用（与登录校验 SecurityUserInfoService 一致）；
 * 到期按日期比较，到期当天仍可用。
 *
 * @author ai
 * @since 2026-11-15
 */
@Mapper
public interface AiInternalTenantMapper {

    /**
     * 分页查询企业
     *
     * @param page 分页
     * @param req  条件
     * @return 分页结果
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select({"<script>",
        "SELECT t.tenant_id, t.tenant_code, t.tenant_name, e.expiration_time AS expire_time,",
        "       e.online_num, e.user_thresholds,",
        "       CASE WHEN t.is_enabled = 0 AND (e.expiration_time IS NULL OR e.expiration_time &gt;= CURDATE())",
        "            THEN 1 ELSE 0 END AS status",
        "FROM sys_tenant t",
        "LEFT JOIN sys_tenant_expansion e ON e.tenant_id = t.tenant_id",
        "WHERE t.delete_flag = 0",
        "<if test='req.keyword != null and req.keyword != \"\"'>",
        "  AND (t.tenant_name LIKE CONCAT('%', #{req.keyword}, '%') OR t.tenant_code LIKE CONCAT('%', #{req.keyword}, '%'))",
        "</if>",
        "<if test='req.tenantIds != null and req.tenantIds.size() > 0'>",
        "  AND t.tenant_id IN <foreach collection='req.tenantIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
        "</if>",
        "<if test='req.status != null and req.status == 1'>",
        "  AND t.is_enabled = 0 AND (e.expiration_time IS NULL OR e.expiration_time &gt;= CURDATE())",
        "</if>",
        "<if test='req.status != null and req.status == 0'>",
        "  AND NOT (t.is_enabled = 0 AND (e.expiration_time IS NULL OR e.expiration_time &gt;= CURDATE()))",
        "</if>",
        "ORDER BY t.tenant_id",
        "</script>"})
    Page<AiTenantBriefVo> page(Page<AiTenantBriefVo> page, @Param("req") AiTenantPageReqVo req);
}
