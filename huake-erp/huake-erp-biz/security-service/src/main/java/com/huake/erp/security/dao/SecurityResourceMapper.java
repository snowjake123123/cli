package com.huake.erp.security.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.security.model.SecurityResource;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SecurityResourceMapper extends BaseMapper<SecurityResource> {

    @InterceptorIgnore(tenantLine = "true")
    List<SecurityResource> findAllResource(@Param("tenantId") Long tenantId);
}
