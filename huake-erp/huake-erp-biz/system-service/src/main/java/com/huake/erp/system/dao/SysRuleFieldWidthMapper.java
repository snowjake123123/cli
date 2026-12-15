package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysRuleFieldWidth;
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
public interface SysRuleFieldWidthMapper extends BaseMapper<SysRuleFieldWidth> {


    /**
     * 查询分页数据
     *
     * @return 对象列表
     */
    List<SysRuleFieldWidth> getList(@Param("pageType") Integer pageType,
                                    @Param("orgId") Long orgId,
                                    @Param("menuId") Long menuId);


    /**
     * 查询默认分页数据
     *
     * @return 对象列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysRuleFieldWidth> getDefaultList(@Param("pageType") Integer pageType,
                                           @Param("menuId") Long menuId);


}

