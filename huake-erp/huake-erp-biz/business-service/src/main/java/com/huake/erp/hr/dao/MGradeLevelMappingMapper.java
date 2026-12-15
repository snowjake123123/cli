package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.MGradeLevelMapping;
import org.apache.ibatis.annotations.Mapper;

/**
 * 职级等级映射预置表 Mapper 接口
 *
 * @author lwk
 * @since 2026-07-04
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MGradeLevelMappingMapper extends BaseMapper<MGradeLevelMapping> {

}
