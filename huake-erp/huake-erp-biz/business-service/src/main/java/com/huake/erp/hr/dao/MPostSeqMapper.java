package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.MPostSeq;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统预置岗位序列表 Mapper 接口
 *
 * @author lwk
 * @since 2026-06-03
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MPostSeqMapper extends BaseMapper<MPostSeq> {

}
