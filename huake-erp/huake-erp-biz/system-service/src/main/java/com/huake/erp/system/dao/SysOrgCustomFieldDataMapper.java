package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysOrgCustomFieldData;
import org.apache.ibatis.annotations.Mapper;

/**
 * 公司自定义字段-数据(SysOrgCustomFieldData)表数据库访问层
 *
 * @author wangkai
 * @since 2023-07-31
 */
@Mapper
public interface SysOrgCustomFieldDataMapper extends BaseMapper<SysOrgCustomFieldData> {

}

