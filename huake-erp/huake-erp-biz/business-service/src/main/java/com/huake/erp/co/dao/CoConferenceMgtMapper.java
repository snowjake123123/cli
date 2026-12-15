package com.huake.erp.co.dao;

import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.vo.common.IdPageVo;
import com.huake.erp.co.vo.req.CoConferenceReqVo;
import com.huake.erp.co.vo.req.CoPlanTaskReqVo;
import com.huake.erp.co.vo.resp.CoConferenceFunnelSelectVo;
import com.huake.erp.co.vo.resp.CoConferenceLiftNumRespVo;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.co.vo.resp.CoConferenceVenueOccupationRespVo;
import com.huake.erp.co.vo.resp.CoPlanTaskDataVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 会议管理持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Mapper
public interface CoConferenceMgtMapper extends BaseMapper<CoConferenceBaseInfo> {

    /**
     * 我的会议分页列表
     *
     * @param page
     * @param reqVo
     * @param userId
     * @return
     */
    Page<CoConferencePageVo> selfPageList(Page<CoConferencePageVo> page,
                                          @Param("reqVo") CoConferenceReqVo reqVo,
                                          @Param("userId") Long userId);

    /**
     * 团队会议分页列表
     *
     * @param page
     * @param reqVo
     * @return
     */
    @DataScope(tableAlias = {"ccbi", "ccbi", "ccud"}, tableColumn = {"moderator_id", "create_by", "dept_or_usr_id"})
    Page<CoConferencePageVo> permissionPageList(Page<CoConferencePageVo> page,
                                                @Param("reqVo") CoConferenceReqVo reqVo);

    CoConferenceLiftNumRespVo selfLeftNum(@Param("orgId") Long orgId, @Param("userId") Long userId);

    @DataScope(tableAlias = {"ccbi", "ccbi", "ccud"}, tableColumn = {"moderator_id", "create_by", "dept_or_usr_id"})
    CoConferenceLiftNumRespVo permissionLeftNum(@Param("reqVo") PermissionParamVo permissionParamVo,
                                                @Param("orgId") Long orgId);

    /**
     * 查询没有关联计划或任务的会议信息（提供给计划，任务）
     *
     * @param reqVo 计划或任务类型
     * @return 会议列表
     */
    @DataScope(tableAlias = {"ccud", "ccbi"}, tableColumn = {"dept_or_usr_id", "create_by"})
    Page<CoConferenceBaseInfo> findListByUnCorrelationId(Page<CoConferenceBaseInfo> page,
                                                         @Param("reqVo") IdPageVo reqVo);

    /**
     * 根据会议id查询关联计划任务信息
     *
     * @param req a
     * @return a
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<CoPlanTaskDataVo> planTaskData(@Param("page") Page<CoPlanTaskReqVo> page,
                                        @Param("req") CoPlanTaskReqVo req);

    @DataScope(tableAlias = {"ccbi", "ccbi", "ccud"}, tableColumn = {"moderator_id", "create_by", "dept_or_usr_id"})
    Page<CoConferencePageVo> listRelationMeeting(Page<CoConferencePageVo> page,
                                                 @Param("reqVo") CoConferenceReqVo reqVo);

    List<CoConferenceFunnelSelectVo> selfFunnelList(@Param("reqVo") CoConferenceReqVo reqVo,
                                                    @Param("userId") Long userId);

    @DataScope(tableAlias = {"ccbi", "ccbi", "ccud"}, tableColumn = {"moderator_id", "create_by", "dept_or_usr_id"})
    List<CoConferenceFunnelSelectVo> permissionFunnelList(@Param("reqVo") CoConferenceReqVo reqVo);

    /**
     * 合并会议及面谈的会议室占用，分别排除编辑中的单据。
     *
     * @param id 会议室ID
     * @param startTime 当天开始时间
     * @param endTime 当天结束时间
     * @param orgId 当前组织ID
     * @param conferenceId 排除的会议ID
     * @param talkId 排除的面谈ID
     * @return 仅含会议室ID及起止时间的占用时段
     */
    List<CoConferenceVenueOccupationRespVo> getVenueOccupationTime(@Param("id") Long id,
                                                                 @Param("startTime") DateTime startTime,
                                                                 @Param("endTime") DateTime endTime,
                                                                 @Param("orgId") Long orgId,
                                                                 @Param("conferenceId") Long conferenceId,
                                                                 @Param("talkId") Long talkId);

    @InterceptorIgnore(tenantLine = "true")
    List<CoConferenceBaseInfo> getNeedRemindAutoDispose();

    @InterceptorIgnore(tenantLine = "true")
    void autoStartConference(@Param("conferenceIds") List<Long> conferenceIds,
                             @Param("date") Date date,
                             @Param("status") Integer status);

    @InterceptorIgnore(tenantLine = "true")
    void autoEndConference(@Param("conferenceIds") List<Long> conferenceIds,
                           @Param("date") Date date,
                           @Param("status") Integer status);

    List<CoConferenceBaseInfo> relatedList(@Param("reqVo") CoConferenceReqVo reqVo);

    List<DownListVo> relatedCorrelationTypeFunnel(@Param("reqVo") CoConferenceReqVo pageReqVo);

    @DataScope(tableAlias = {"ccbi", "ccbi", "ccud"}, tableColumn = {"moderator_id", "create_by", "dept_or_usr_id"})
    boolean isPanoramaPermission(@Param("reqVo") CoConferenceReqVo reqVo);
}
