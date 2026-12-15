package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoTaskTemplate;
import com.huake.erp.co.entity.CoTaskTemplateParticipant;
import com.huake.erp.co.vo.req.task.CoTaskTemplatePageReqVo;
import com.huake.erp.co.vo.resp.task.CoTaskTemplatePageRespVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 任务模板表 Mapper 接口
 *
 * @author lw
 * @date 2024/10/29
 */
@Mapper
public interface CoTaskTemplateMapper extends BaseMapper<CoTaskTemplate> {


    /**
     * 任务列表查询
     *
     * @param page
     * @param pageReqVo
     * @return
     */
    @AccessControl(post = true, dept = true)
    Page<CoTaskTemplatePageRespVo> page(@Param("page") Page<CoTaskTemplatePageRespVo> page,
                                        @Param("reqVo") CoTaskTemplatePageReqVo pageReqVo);

    @InterceptorIgnore(tenantLine = "true")
    int saveBatchSql(@Param("templates") List<CoTaskTemplate> tasks);


    void removeTaskDatas(@Param("templateIds") List<Long> templateIds);

    @AccessControl(post = true, dept = true)
    Long templateTotalCount(@Param("reqVo") CoTaskTemplatePageReqVo pageReqVo);

    /**
     * 最近模板的引用数量
     *
     * @param pageReqVo
     * @return {@link Long }
     */
    @AccessControl(post = true, dept = true)
    Long templateLastCount(@Param("reqVo") CoTaskTemplatePageReqVo pageReqVo);

    @AccessControl(post = true, dept = true)
    List<CoTaskTemplateParticipant> templateParticipantFunnel(@Param("reqVo") CoTaskTemplatePageReqVo pageReqVo);

    @AccessControl(post = true, dept = true)
    Integer noTemplatePerson(@Param("reqVo") CoTaskTemplatePageReqVo pageReqVo);

    @AccessControl(post = true, dept = true)
    List<String> tagFunnel(@Param("reqVo") CoTaskTemplatePageReqVo pageReqVo);

    @InterceptorIgnore(tenantLine = "true")
    CoTaskTemplate getTemplateById(@Param("templateId") Long templateId);

    @InterceptorIgnore(tenantLine = "true")
    int updateTimeById(@Param("template") CoTaskTemplate template);

    @AccessControl(post = true, dept = true)
    boolean isPanoramaPermission(@Param("reqVo") CoTaskTemplatePageReqVo pageReqVo);
}
