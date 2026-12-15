package com.huake.erp.co.controller.report;

import com.huake.erp.co.service.report.CoWrRecordActivityService;
import com.huake.erp.co.vo.req.report.CoWrRecordAttachmentReqVo;
import com.huake.erp.co.vo.resp.report.CoWrActivityRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordAttachmentRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecipientRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 工作报告中心-报告动态/附件 Controller
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "wr")
@Api(tags = "工作报告中心-报告动态与附件")
public class CoWrRecordActivityController {

    @Resource
    private CoWrRecordActivityService coWrRecordActivityService;

    /**
     * 动态时间线
     *
     * @param recordId  报告ID
     * @param versionId 版本ID
     * @return 动态列表
     */
    @ApiOperation("工作报告中心-动态时间线")
    @GetMapping("activity/list")
    public BaseResult<List<CoWrActivityRespVo>> activityList(@RequestParam("recordId") Long recordId,
                                                             @RequestParam(value = "versionId", required = false) Long versionId) {
        return coWrRecordActivityService.timeline(recordId, versionId);
    }

    /**
     * 收件人列表
     *
     * @param versionId 版本ID
     * @return 收件人列表
     */
    @ApiOperation("工作报告中心-收件人列表")
    @GetMapping("recipient/list")
    public BaseResult<List<CoWrRecipientRespVo>> recipientList(@RequestParam("versionId") Long versionId) {
        return coWrRecordActivityService.recipients(versionId);
    }

    /**
     * 新增附件
     *
     * @param reqVo 附件参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-新增附件")
    @PostMapping("attachment/add")
    @SysLog(value = "工作报告中心-新增附件", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> addAttachment(@RequestBody CoWrRecordAttachmentReqVo reqVo) {
        return coWrRecordActivityService.addAttachment(reqVo);
    }

    /**
     * 附件列表
     *
     * @param recordId 报告ID
     * @return 附件列表
     */
    @ApiOperation("工作报告中心-附件列表")
    @GetMapping("attachment/list")
    public BaseResult<List<CoWrRecordAttachmentRespVo>> attachmentList(@RequestParam("recordId") Long recordId) {
        return coWrRecordActivityService.attachments(recordId);
    }

    /**
     * 删除附件
     *
     * @param reqVo 附件参数
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-删除附件")
    @PostMapping("attachment/delete")
    @SysLog(value = "工作报告中心-删除附件", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteAttachment(@RequestBody CoWrRecordAttachmentReqVo reqVo) {
        return coWrRecordActivityService.deleteAttachment(reqVo);
    }

    /**
     * 删除评论
     *
     * @param activityId 评论ID
     * @return 是否成功
     */
    @ApiOperation("工作报告中心-删除评论")
    @PostMapping("record/comment/delete")
    @SysLog(value = "工作报告中心-删除评论", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteComment(@RequestParam("activityId") Long activityId) {
        return coWrRecordActivityService.deleteComment(activityId);
    }
}
