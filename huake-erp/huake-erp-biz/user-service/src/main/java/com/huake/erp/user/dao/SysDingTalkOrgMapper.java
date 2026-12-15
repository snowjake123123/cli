package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysDingTalkOrg;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 钉钉组织绑定表 Mapper
 *
 * @author lwk
 * @since 2026-07-22
 */
@Mapper
public interface SysDingTalkOrgMapper extends BaseMapper<SysDingTalkOrg> {

    @InterceptorIgnore(tenantLine = "true")
    List<SysDingTalkOrg> selectActiveOrgsForJob(@Param("activeStatus") Integer activeStatus);

    /**
     * 钉钉企业在全系统唯一，因此该查询不受租户插件限制。
     */
    @InterceptorIgnore(tenantLine = "true")
    SysDingTalkOrg selectByDingCorpId(@Param("dingCorpId") String dingCorpId);

    @InterceptorIgnore(tenantLine = "true")
    SysDingTalkOrg selectActiveById(@Param("id") Long id,
                                    @Param("tenantId") Long tenantId,
                                    @Param("orgId") Long orgId,
                                    @Param("activeStatus") Integer activeStatus);

    @InterceptorIgnore(tenantLine = "true")
    int updateSyncSuccess(@Param("id") Long id,
                          @Param("tenantId") Long tenantId,
                          @Param("orgId") Long orgId,
                          @Param("syncTime") Date syncTime,
                          @Param("operatorId") Long operatorId);

    @InterceptorIgnore(tenantLine = "true")
    int updateSyncFailed(@Param("id") Long id,
                         @Param("tenantId") Long tenantId,
                         @Param("orgId") Long orgId,
                         @Param("errorCode") String errorCode,
                         @Param("errorMessage") String errorMessage,
                         @Param("operatorId") Long operatorId);
}
