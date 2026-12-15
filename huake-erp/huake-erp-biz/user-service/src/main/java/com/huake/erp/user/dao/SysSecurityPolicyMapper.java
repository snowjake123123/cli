package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.IpLocation;
import com.huake.erp.user.entity.SysSecurityPolicy;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 安全策略(SysSecurityPolicy)表数据库访问层
 *
 * @author kimi
 * @since 2023-11-06
 */
@Mapper
public interface SysSecurityPolicyMapper extends BaseMapper<SysSecurityPolicy> {

    List<IpLocation> selectAreas(@Param("commonLanding") String commonLanding);

    @InterceptorIgnore(tenantLine = "true")
    SysSecurityPolicy selectOrgSecurityPolicy(@Param("orgId") Long orgId,
                                              @Param("tenantId") Long tenantId);

}

