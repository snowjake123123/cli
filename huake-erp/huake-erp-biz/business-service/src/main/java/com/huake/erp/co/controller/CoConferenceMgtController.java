package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.entity.CoTaskComment;
import com.huake.erp.co.service.CoConferenceMgtService;
import com.huake.erp.co.vo.req.CoConferenceAddPlanReqVo;
import com.huake.erp.co.vo.req.CoConferenceAddTaskReqVo;
import com.huake.erp.co.vo.req.CoConferenceCancelReqVo;
import com.huake.erp.co.vo.req.CoConferenceReqVo;
import com.huake.erp.co.vo.req.CoConferenceUpsertVo;
import com.huake.erp.co.vo.req.CoPlanTaskReqVo;
import com.huake.erp.co.vo.req.CoRelationReqVo;
import com.huake.erp.co.vo.req.task.CoTaskCommentVo;
import com.huake.erp.co.vo.resp.CoConferenceCountRespVo;
import com.huake.erp.co.vo.resp.CoConferenceDetailRespVo;
import com.huake.erp.co.vo.resp.CoConferenceFunnelRespVo;
import com.huake.erp.co.vo.resp.CoConferenceLiftNumRespVo;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.co.vo.resp.CoConferenceTypeVo;
import com.huake.erp.co.vo.resp.CoConferenceUserInfoRespVo;
import com.huake.erp.co.vo.resp.CoConferenceVenueOccupationRespVo;
import com.huake.erp.co.vo.resp.CoConferenceVenueVo;
import com.huake.erp.co.vo.resp.CoPlanTaskDataVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.simpleframework.xml.core.Validate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 会议管理控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Api(tags = "会议管理控制层")
@RestController
@RequestMapping(ApiUrlConstant.CO + "conference")
public class CoConferenceMgtController {

    @Resource
    private CoConferenceMgtService conferenceMgtService;

    @ApiOperation("新增")
    @PostMapping("/insert")
    public BaseResult<CoConferenceBaseInfo> insert(@Validate @RequestBody CoConferenceUpsertVo upsertVo) {
        CoConferenceBaseInfo insert = conferenceMgtService.insert(upsertVo);
        return BaseResult.ofSuccess(insert);
    }

    @ApiOperation("删除")
    @PostMapping("/delete")
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return conferenceMgtService.delete(ids);
    }


    @ApiOperation("修改")
    @PostMapping("/edit/{id}")
    public BaseResult<Integer> edit(@PathVariable("id") Long id, @RequestBody CoConferenceUpsertVo upsertVo) {
        return conferenceMgtService.edit(id, upsertVo);
    }

    @ApiOperation("会议列表: 0：我 的， 1 团队")
    @PostMapping("/list/leftNum")
    public BaseResult<CoConferenceLiftNumRespVo> leftNum(@RequestParam(value = "tab", defaultValue = "0") Integer tab) {
        return BaseResult.ofSuccess(conferenceMgtService.leftNum(tab));
    }

    @ApiOperation("会议列表")
    @PostMapping("/list")
    public BaseResult<Page<CoConferencePageVo>> pageList(@RequestBody CoConferenceReqVo reqVo) {
        Page<CoConferencePageVo> coConferencePageVoPage = conferenceMgtService.pageList(reqVo);
        return BaseResult.ofSuccess(coConferencePageVoPage);
    }

    @ApiOperation("会议详情")
    @PostMapping("/get/{id}")
    public BaseResult<CoConferenceDetailRespVo> getById(@PathVariable("id") Long id) {
        return conferenceMgtService.findById(id);
    }

    @ApiOperation("预约会议漏斗数据")
    @PostMapping("/list/funnel")
    public BaseResult<CoConferenceFunnelRespVo> getFunnelData(@RequestBody CoConferenceReqVo reqVo) {
        return conferenceMgtService.getFunnelData(reqVo);
    }

    @ApiOperation("会议类型下拉列表")
    @PostMapping("/typeList")
    public BaseResult<List<CoConferenceTypeVo>> getTypeList() {
        return conferenceMgtService.getTypeList();
    }

    @ApiOperation("会议地点列表")
    @PostMapping("/venueList")
    public BaseResult<List<CoConferenceVenueVo>> getVenueList() {
        return conferenceMgtService.getVenueList();
    }

    /**
     * 查询会议室的会议及面谈占用时段，兼容现有调用方的路径和查询参数。
     *
     * @param id 会议室ID
     * @param conferenceId 编辑时排除的会议ID，可为空
     * @param talkId 编辑时排除的面谈ID，可为空
     * @param selectDate 查询日期
     * @return 仅含会议室ID及起止时间的占用信息
     */
    @ApiOperation("会议室时间占用信息（含面谈）")
    @PostMapping("/venueOccupationTime/{id}")
    public BaseResult<List<CoConferenceVenueOccupationRespVo>> getVenueOccupationTime(
            @PathVariable("id") Long id,
            @RequestParam(value = "conferenceId", required = false) Long conferenceId,
            @RequestParam(value = "talkId", required = false) Long talkId,
            @RequestParam(value = "date") Date selectDate) {
        return conferenceMgtService.getVenueOccupationTime(id, conferenceId, talkId, selectDate);
    }

    @ApiOperation("开始会议")
    @PostMapping("/start")
    public BaseResult<Integer> startConference(@RequestBody CoConferenceCancelReqVo reqVo) {
        return conferenceMgtService.startConference(reqVo.getId());
    }

    @ApiOperation("取消会议")
    @PostMapping("/cancel")
    public BaseResult<Integer> cancelConference(@RequestBody CoConferenceCancelReqVo reqVo) {
        return conferenceMgtService.cancelConference(reqVo);
    }

    @ApiOperation("结束会议")
    @PostMapping("/end")
    public BaseResult<Integer> endConference(@RequestBody CoConferenceCancelReqVo reqVo) {
        return conferenceMgtService.endConference(reqVo.getId());
    }

    @ApiOperation("状态切换")
    @PostMapping("/change")
    public BaseResult<Integer> changeStatus(@RequestBody CoConferenceCancelReqVo reqVo) {
        return conferenceMgtService.changeStatus(reqVo);
    }

    @ApiOperation("状态切换前置校验")
    @PostMapping("/changeVaild")
    public BaseResult<Integer> changeVaild(@RequestBody CoConferenceCancelReqVo reqVo) {
        return conferenceMgtService.changeVaild(reqVo);
    }

    @ApiOperation("会议邀请反馈")
    @PostMapping("/invite/{id}")
    public BaseResult<Integer> changeInvitedStatus(@PathVariable("id") Long id,
                                                   @RequestParam(value = "status") Integer status) {
        return conferenceMgtService.changeInvitedStatus(id, status);
    }

    @ApiOperation("关联选择会议列表")
    @PostMapping("/related/meeting/list")
    public BaseResult<Page<CoConferencePageVo>> relatedMeeting(@RequestBody CoConferenceReqVo reqVo) {
        return conferenceMgtService.relatedMeeting(reqVo);
    }

    /**
     * 根据关联id查询会议信息（提供给计划，任务）
     *
     * @param reqVo 未关联的请求对象
     * @return 会议列表
     */
    @ApiOperation("根据关联id查询会议信息（提供给计划，任务）")
    @PostMapping("/correlation/list")
    public BaseResult<List<CoConferenceBaseInfo>> findListByCorrelationId(@RequestBody CoRelationReqVo reqVo) {
        return conferenceMgtService.findListByCorrelationId(reqVo);
    }

    /**
     * 根据关联id查询会议信息（提供给计划，任务）
     *
     * @param reqVo 未关联的请求对象
     * @return 会议列表
     */
    @ApiOperation("查询已关联会议信息-会议类型漏斗）")
    @PostMapping("/related/correlation/funnel")
    public BaseResult<List<DownListVo>> relatedCorrelationTypeFunnel(@RequestBody CoRelationReqVo reqVo) {
        return conferenceMgtService.relatedCorrelationTypeFunnel(reqVo);
    }

    /**
     * 任务管理-获取任务分类数量信息
     *
     * @return 获取任务分类数量信息
     */
    @ApiOperation("获取会议关联项数量")
    @GetMapping("related/count/{id}")
    public BaseResult<CoConferenceCountRespVo> relatedCount(@PathVariable("id") Long id) {
        return conferenceMgtService.relatedCount(id);
    }

    @ApiOperation("查询没有关联计划或任务的会议信息（提供给计划，任务）")
    @PostMapping("/un/correlation/list")
    public BaseResult<Page<CoConferencePageVo>> findListByUnCorrelationId(@RequestBody CoRelationReqVo reqVo) {
        return conferenceMgtService.findListByUnCorrelationId(reqVo);
    }

    @ApiOperation("查看参会人员")
    @PostMapping("/view/participants/{id}")
    public BaseResult<Page<CoConferenceUserInfoRespVo>> viewParticipants(@PathVariable("id") Long id,
                                                                         @RequestBody PageVO pageVO) {
        return conferenceMgtService.viewParticipants(id, pageVO);
    }

    @ApiOperation("会议查询计划，任务信息")
    @PostMapping("/relation/planTaskData")
    public BaseResult<Page<CoPlanTaskDataVo>> planTaskData(@RequestBody CoPlanTaskReqVo req) {
        return conferenceMgtService.planTaskData(req);
    }

    @ApiOperation("会议详情-新增任务")
    @PostMapping("/details/insert/task")
    public BaseResult<Integer> detailsInsertTask(@RequestBody @Validated CoConferenceAddTaskReqVo reqVo) {
        return conferenceMgtService.detailsInsertTask(reqVo);
    }

    @ApiOperation("会议详情-新增计划")
    @PostMapping("/details/insert/plan")
    public BaseResult<Integer> detailsInsertPlan(@RequestBody @Validated CoConferenceAddPlanReqVo reqVo) {
        return conferenceMgtService.detailsInsertPlan(reqVo);
    }

    @ApiOperation("任务动态评论信息新增")
    @PostMapping("/comment/add")
    public BaseResult<Long> cooperatePlan(@RequestBody CoTaskCommentVo commentVo) {
        return conferenceMgtService.commentInsert(commentVo);
    }

    @ApiOperation("动态评论删除接口")
    @GetMapping("/comment/delete/{id}")
    @SysLog(value = "任务管理-动态评论删除接口", logType = LogEnumType.DEL)
    public BaseResult<Object> commentDelete(@PathVariable("id") Long id) {
        return conferenceMgtService.commentDelete(id);
    }

    @ApiOperation("任务管理-查询任务动态评论信息")
    @GetMapping("/comment/{conferenceId}")
    public BaseResult<List<CoTaskComment>> getCommentByTaskId(@PathVariable("conferenceId") Long conferenceId) {
        return conferenceMgtService.getCommentByTaskId(conferenceId);
    }

}
