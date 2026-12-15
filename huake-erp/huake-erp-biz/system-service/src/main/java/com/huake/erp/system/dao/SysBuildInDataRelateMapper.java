package com.huake.erp.system.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysBuildInDataRelate;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户内置数据引用表(SysBuildInDataRelate)表数据库访问层
 *
 * @author kimi
 * @since 2023-09-14
 */
@Mapper
public interface SysBuildInDataRelateMapper extends JhBaseMapper<SysBuildInDataRelate> {
}

