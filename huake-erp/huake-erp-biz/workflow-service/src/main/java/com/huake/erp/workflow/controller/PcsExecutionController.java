package com.huake.erp.workflow.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsOperationEnum;
import com.huake.erp.model.workflow.vo.req.PcsDoneListReq;
import com.huake.erp.model.workflow.vo.req.PcsLatestApprovalChainReq;
import com.huake.erp.model.workflow.vo.req.PcsMyApplyListReq;
import com.huake.erp.model.workflow.vo.req.PcsTodoListReq;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordResp;
import com.huake.erp.model.workflow.vo.resp.PcsDoneListResp;
import com.huake.erp.model.workflow.vo.resp.PcsLatestApprovalChainResp;
import com.huake.erp.model.workflow.vo.resp.PcsApprovalStageResp;
import com.huake.erp.model.workflow.vo.resp.PcsMyApplyListResp;
import com.huake.erp.model.workflow.vo.resp.PcsOperationVo;
import com.huake.erp.model.workflow.vo.resp.PcsTodoListResp;
import com.huake.erp.workflow.service.PcsApprovalChainQueryService;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.service.PcsProcessService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-03-08
 */
@RestController
@Api(tags = "流程实例")
@RequestMapping(ApiUrlConstant.WORKFLOW + "v1/execution")
public class PcsExecutionController {
    @Resource
    private PcsHiExecutionService hiExecutionService;

    @Resource
    private PcsProcessService processService;

    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PcsApprovalChainQueryService approvalChainQueryService;

    /**
     * 审核同意
     *
     * @param formId  表单ID
     * @param comment 审核意见
     * @return 结果
     */
    @PostMapping("agree")
    @ApiOperation(value = "审核同意", notes = "审核同意")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "formId", value = "表单ID", required = true, dataTypeClass = Long.class),
            @ApiImplicitParam(name = "comment", value = "审核意见", dataTypeClass = String.class)
    })
    @SysLog(value = "审核同意", logType = LogEnumType.UPDATE)
    public BaseResult<String> agree(Long formId, String comment) {
        processService.approve(formId, comment, PcsOperationEnum.AGREE.getCode());
        return BaseResult.ofSuccess();
    }

    /**
     * 审核拒绝
     *
     * @param formId  表单ID
     * @param comment 审核意见
     * @return 结果
     */
    @PostMapping("reject_final")
    @ApiOperation(value = "审核拒绝", notes = "审核拒绝")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "formId", value = "表单ID", required = true, dataTypeClass = Long.class),
            @ApiImplicitParam(name = "comment", value = "审核意见", dataTypeClass = String.class)
    })
    @SysLog(value = "审核拒绝", logType = LogEnumType.UPDATE)
    public BaseResult<String> rejectFinal(Long formId, String comment) {
        processService.approve(formId, comment, PcsOperationEnum.RETURN.getCode());
        return BaseResult.ofSuccess();
    }

    @PostMapping("reject")
    @ApiOperation(value = "审批驳回", notes = "审批驳回")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "formId", value = "表单ID", required = true, dataTypeClass = Long.class),
            @ApiImplicitParam(name = "comment", value = "审核意见", dataTypeClass = String.class)
    })
    @SysLog(value = "审批驳回", logType = LogEnumType.UPDATE)
    public BaseResult<String> reject(Long formId, String comment) {
        processService.approve(formId, comment, PcsOperationEnum.REJECT.getCode());
        return BaseResult.ofSuccess();
    }

    /**
     * 转交
     *
     * @param formId 表单ID
     * @return 结果
     */
    @PostMapping("transmit")
    @ApiOperation(value = "转交", notes = "转交")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "formId", value = "表单ID", required = true, dataTypeClass = Long.class),
            @ApiImplicitParam(name = "transferUserId", value = "转交对象id", dataTypeClass = Long.class),
            @ApiImplicitParam(name = "transferUser", value = "转交对象", dataTypeClass = String.class)
    })
    @SysLog(value = "转交", logType = LogEnumType.UPDATE)
    public BaseResult<String> transmit(Long formId, Long transferUserId, String transferUser) {
        processService.transmit(formId, transferUserId, transferUser, PcsOperationEnum.TRANSMIT.getCode());
        return BaseResult.ofSuccess();
    }

    /**
     * 反审核
     *
     * @param formId 表单ID
     * @return 结果
     */
    @PostMapping("revoke")
    @ApiOperation(value = "反审核", notes = "反审核")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "formId", value = "表单ID", required = true, dataTypeClass = Long.class)
    })
    @SysLog(value = "反审核", logType = LogEnumType.UPDATE)
    public BaseResult<String> revoke(Long formId) {
        processService.approve(formId, "", PcsOperationEnum.REVOKED.getCode());
        return BaseResult.ofSuccess();
    }

    /**
     * 查询操作权限
     *
     * @param formId 表单ID
     * @return 结果
     */
    @PostMapping("operation")
    @ApiOperation(value = "查询当前用户的流程权限", notes = "查询当前用户的流程权限")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "formId", value = "表单ID", required = true, dataTypeClass = Long.class)
    })
    public BaseResult<PcsOperationVo> operation(Long formId) {
        return hiExecutionService.getOperationForUser(formId);
    }

    /**
     * 查询BPMN
     *
     * @param formId 表单ID
     * @return 结果
     */
    @PostMapping("bpmn/{formId}")
    @ApiOperation(value = "获取BPMN", notes = "流程预览")
    public BaseResult<String> getBpmn(@PathVariable("formId") Long formId) {
        return hiExecutionService.getBpmn(formId);
    }

    /**
     * 查询审核记录
     *
     * @param formId 表单ID
     * @return 结果
     */
    @PostMapping("app_record/{formId}")
    @ApiOperation(value = "查询审核记录", notes = "查询审核记录")
    public BaseResult<List<PcsAppRecordResp>> getAppRecords(@PathVariable("formId") Long formId) {
        return hiExecutionService.getAppRecords(formId);
    }

    /**
     * 查询全部审核记录
     *
     * @param formId 表单ID
     * @return 结果
     */
    @PostMapping("app_record_all/{formId}")
    @ApiOperation(value = "查询全部审核记录", notes = "查询全部审核记录")
    public BaseResult<List<PcsAppRecordResp>> getAllAppRecords(@PathVariable("formId") Long formId) {
        return hiExecutionService.getAllAppRecords(formId);
    }

    /**
     * 查询最新审批链路
     *
     * @param req 查询参数
     * @return 最新审批链路
     */
    @PostMapping("latest_chain")
    @ApiOperation(value = "查询最新审批链路", notes = "查询单据最新审批链路")
    public BaseResult<PcsLatestApprovalChainResp> getLatestApprovalChain(@RequestBody PcsLatestApprovalChainReq req) {
        return approvalChainQueryService.getLatestApprovalChain(req);
    }

    @PostMapping("attendance_chains")
    @ApiOperation(value = "查询考勤申请全部审批阶段",
            notes = "按流程开始时间返回提交、修改、取消阶段及各阶段审批链")
    public BaseResult<List<PcsApprovalStageResp>> getAttendanceApprovalStages(
            @RequestBody PcsLatestApprovalChainReq req) {
        return approvalChainQueryService.getAttendanceApprovalStages(req);
    }

    /**
     * 查询待办任务列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    @PostMapping("list/todo")
    @ApiOperation(value = "查询待办任务", notes = "查询待办任务")
    public BaseResult<Page<PcsTodoListResp>> listTodo(@RequestBody PcsTodoListReq req) {
        return hiExecutionService.listTodo(req);
    }

    /**
     * 查询已办任务列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    @PostMapping("list/done")
    @ApiOperation(value = "查询已办任务", notes = "查询已办任务")
    public BaseResult<Page<PcsDoneListResp>> listDone(@RequestBody PcsDoneListReq req) {
        return hiExecutionService.listDone(req);
    }

    /**
     * 查询我的申请列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    @PostMapping("list/my_apply")
    @ApiOperation(value = "查询我的申请", notes = "查询我的申请")
    public BaseResult<Page<PcsMyApplyListResp>> listMyApply(@RequestBody PcsMyApplyListReq req) {
        return hiExecutionService.listMyApply(req);
    }

    /**
     * 催办
     *
     * @param formId 单据编号
     * @return 结果
     */
    @PostMapping("remind/{formId}")
    @ApiOperation(value = "催办", notes = "催办")
    @SysLog(value = "催办", logType = LogEnumType.UPDATE)
    public BaseResult<Object> remind(@PathVariable("formId") Long formId) {
        return hiExecutionService.remind(formId);
    }

    /**
     * 批量取消待办
     *
     * @param formIds 单据编号
     * @return 结果
     */
    @PostMapping("cancel")
    @ApiOperation(value = "批量取消待办", notes = "批量取消待办")
    @SysLog(value = "批量取消待办", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@RequestBody List<Long> formIds) {
        processOperation.batchCancel(formIds);
        return BaseResult.ofSuccess();
    }

}
