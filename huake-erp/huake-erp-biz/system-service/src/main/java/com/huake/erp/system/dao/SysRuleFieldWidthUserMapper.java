package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysRuleFieldWidth;
import com.huake.erp.model.system.entity.SysRuleFieldWidthUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统字段宽度配置(SysRuleFieldWidth)表数据库访问层
 *
 * @author sunxk
 * @since 2023-12-06
 */
@Mapper
public interface SysRuleFieldWidthUserMapper extends BaseMapper<SysRuleFieldWidthUser> {

    List<SysRuleFieldWidth> getList(@Param("pageType") Integer pageType,
                                    @Param("orgId") Long orgId,
                                    @Param("userId") Long userId,
                                    @Param("menuId") Long menuId);
}

