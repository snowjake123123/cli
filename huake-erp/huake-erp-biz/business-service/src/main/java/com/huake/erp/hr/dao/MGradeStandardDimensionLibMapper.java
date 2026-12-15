package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.MGradeStandardDimensionLib;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统预置关键维度库 Mapper 接口
 *
 * @author lwk
 * @since 2026-06-23
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MGradeStandardDimensionLibMapper extends BaseMapper<MGradeStandardDimensionLib> {

}
