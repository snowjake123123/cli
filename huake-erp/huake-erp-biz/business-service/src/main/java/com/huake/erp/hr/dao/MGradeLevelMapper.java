package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.MGradeLevel;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统预置职级表 Mapper 接口
 *
 * @author lwk
 * @since 2026-06-09
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MGradeLevelMapper extends BaseMapper<MGradeLevel> {

}
