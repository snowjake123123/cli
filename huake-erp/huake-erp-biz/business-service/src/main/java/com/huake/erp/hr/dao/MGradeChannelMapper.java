package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.MGradeChannel;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统预置职级通道表 Mapper 接口
 *
 * @author lwk
 * @since 2026-06-03
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MGradeChannelMapper extends BaseMapper<MGradeChannel> {

}
