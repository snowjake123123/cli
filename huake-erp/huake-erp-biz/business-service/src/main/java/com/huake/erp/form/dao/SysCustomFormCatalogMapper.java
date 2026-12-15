package com.huake.erp.form.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.form.entity.SysCustomFormCatalog;
import com.huake.erp.form.vo.req.SysCustomFormCatalogPageReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormCatalogDetailRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormCatalogPageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 自定义表单分类表 Mapper
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@Mapper
public interface SysCustomFormCatalogMapper extends BaseMapper<SysCustomFormCatalog> {

    @InterceptorIgnore(tenantLine = "true")
    List<SysCustomFormCatalog> selectNameList(@Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    Page<SysCustomFormCatalogPageRespVo> page(Page<SysCustomFormCatalogPageRespVo> page,
                                              @Param("req") SysCustomFormCatalogPageReqVo req,
                                              @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    SysCustomFormCatalogDetailRespVo selectDetail(@Param("id") Long id, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysCustomFormCatalog> selectAllByIds(@Param("orgId") Long orgId, @Param("ids") Collection<Long> ids);
}
