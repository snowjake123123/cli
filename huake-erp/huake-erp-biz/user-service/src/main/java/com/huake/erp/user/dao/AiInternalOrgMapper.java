package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.user.internal.ai.AiOrgBriefVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 公司（组织）名称查询（跨企业，不受租户拦截；已删除的公司也返回，历史记录仍要显示名称）。
 *
 * @author ai
 * @since 2026-11-24
 */
@Mapper
public interface AiInternalOrgMapper {

    /**
     * 按 ID 查公司名称
     *
     * @param orgIds 公司 ID，非空
     * @return 存在的公司
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select({"<script>",
        "SELECT org_id, org_name FROM sys_organization",
        "WHERE org_id IN <foreach collection='orgIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
        "</script>"})
    List<AiOrgBriefVo> byIds(@Param("orgIds") List<Long> orgIds);
}
