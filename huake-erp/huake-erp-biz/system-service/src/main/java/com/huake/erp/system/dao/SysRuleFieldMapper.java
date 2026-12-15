package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysRuleField;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统：菜单-字段配置(SysMenuFieldConfig)表数据库访问层
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Mapper
public interface SysRuleFieldMapper extends BaseMapper<SysRuleField> {

}

