package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoConferenceTemplate;
import com.huake.erp.co.vo.req.CoConferenceTemplatePageReqVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplateFunnelSelectVo;
import com.huake.erp.co.vo.resp.CoConferenceTemplatePageRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 会议模板表 Mapper 接口
 *
 * @author lw
 * @date 2024/10/29
 */
@Mapper
public interface CoConferenceTemplateMapper extends BaseMapper<CoConferenceTemplate> {


    /**
     * 会议列表查询
     *
     * @param page      分页参数
     * @param pageReqVo 查询参数
     * @return {@link Page<CoConferenceTemplatePageRespVo> }
     */
    @DataScope(tableAlias = {"temp", "temp", "part"}, tableColumn = {"moderator_id", "create_by", "user_id"}, isSubLastQuota = true)
    Page<CoConferenceTemplatePageRespVo> page(@Param("page") Page<CoConferenceTemplatePageRespVo> page,
                                              @Param("reqVo") CoConferenceTemplatePageReqVo pageReqVo);

    @InterceptorIgnore(tenantLine = "true")
    int saveBatchSql(@Param("templates") List<CoConferenceTemplate> tasks);


    void removeConferenceDatas(@Param("templateIds") List<Long> templateIds);

    @DataScope(tableAlias = {"temp", "temp", "part"}, tableColumn = {"moderator_id", "create_by", "user_id"}, isSubLastQuota = true)
    Long templateTotalCount(@Param("reqVo") CoConferenceTemplatePageReqVo pageReqVo);

    /**
     * 最近模板的引用数量
     *
     * @param pageReqVo 查询参数
     * @return {@link Long }
     */
    @DataScope(tableAlias = {"temp", "temp", "part"}, tableColumn = {"moderator_id", "create_by", "user_id"}, isSubLastQuota = true)
    Long templateLastCount(@Param("reqVo") CoConferenceTemplatePageReqVo pageReqVo);

    @DataScope(tableAlias = {"temp", "temp", "part"}, tableColumn = {"moderator_id", "create_by", "user_id"}, isSubLastQuota = true)
    List<CoConferenceTemplateFunnelSelectVo> templateParticipantFunnel(@Param("reqVo") CoConferenceTemplatePageReqVo pageReqVo);

    @InterceptorIgnore(tenantLine = "true")
    int updateTimeById(@Param("template") CoConferenceTemplate template);

    @InterceptorIgnore(tenantLine = "true")
    CoConferenceTemplate selectByTemplateId(@Param("templateId") Long templateId);

    @DataScope(tableAlias = {"temp", "temp", "part"}, tableColumn = {"moderator_id", "create_by", "user_id"}, isSubLastQuota = true)
    boolean isPanoramaPermission(@Param("reqVo") CoConferenceTemplatePageReqVo pageReqVo);
}
