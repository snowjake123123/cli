package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.entity.SysIpHomeWhiteList;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.io.Serializable;
import java.util.List;

/**
 * ip归属地临时白名单(SysIpHomeWhiteList)表数据库访问层
 *
 * @author kimi
 * @since 2023-11-06
 */
@Mapper
public interface SysIpHomeWhiteListMapper extends JhBaseMapper<SysIpHomeWhiteList> {
    @InterceptorIgnore(tenantLine = "true")
    List<SysIpHomeWhiteList> selectUserIpHomeWhiteList(@Param("userId") Long userId,
                                                       @Param("orgId") Long orgId,
                                                       @Param("tenantId") Long tenantId);

    @Override
    @InterceptorIgnore(tenantLine = "true")
    int deleteById(@Param("id") Serializable id);

    int insertOne(@Param("entity") SysIpHomeWhiteList ipHomeWhiteList);
}

