package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysOrgSchemeField;
import com.huake.erp.model.system.vo.resp.SysOrgFieldSchemeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 公司全局页面字段配置(SysOrgSchemeField)表数据库访问层
 *
 * @author wangkai
 * @since 2023-08-03
 */
@Mapper
public interface SysOrgSchemeFieldMapper extends BaseMapper<SysOrgSchemeField> {

    /**
     * 查询公司可配置的字段
     *
     * @param menuId 菜单ID
     * @param orgId  公司ID
     * @return list
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysOrgFieldSchemeVo> listField(@Param("menuId") Long menuId,
                                        @Param("orgId") Long orgId);

    /**
     * 查询公司已配置的字段
     *
     * @param menuId 菜单ID
     * @param orgId  公司ID
     * @return list
     */
    List<SysOrgSchemeField> list(@Param("menuId") Long menuId,
                                 @Param("orgId") Long orgId);
}

