package com.huake.erp.workflow.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsOperationEnum;
import com.huake.erp.model.workflow.vo.req.PcsDoneListReq;
import com.huake.erp.model.workflow.vo.req.PcsMyApplyListReq;
import com.huake.erp.model.workflow.vo.req.PcsTodoListReq;
import com.huake.erp.model.workflow.vo.resp.PcsDoneListResp;
import com.huake.erp.model.workflow.vo.resp.PcsMyApplyListResp;
import com.huake.erp.model.workflow.vo.resp.PcsOperationVo;
import com.huake.erp.model.workflow.vo.resp.PcsTodoListResp;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.service.app.PcsHiExecutionAppService;
import com.huake.erp.workflow.service.app.PcsProcessAppService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * app审批处理
 *
 * @author heyangyang
 * @since 2025-01-07
 */
@RestController
@Api(tags = "app端流程实例")
@RequestMapping(ApiUrlConstant.WORKFLOW_APP + "v1/execution")
public class PcsExecutionAppController {
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private PcsHiExecutionAppService pcsHiExecutionAppService;
    @Resource
    private PcsProcessAppService pcsProcessAppService;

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
     * 查询流程实例详情
     *
     * @param formId 表单ID
     * @return 查询结果
     */
    @GetMapping("detail/{formId}")
    @ApiOperation(value = "查询流程实例详情", notes = "查询流程实例详情")
    @ApiImplicitParam(name = "formId", value = "表单ID", required = true, dataTypeClass = Long.class)
    public BaseResult<PcsMyApplyListResp> detail(@PathVariable(name = "formId") Long formId) {
        return pcsHiExecutionAppService.detail(formId);
    }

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
        pcsProcessAppService.approve(formId, comment, PcsOperationEnum.AGREE.getCode());
        return BaseResult.ofSuccess();
    }

    /**
     * 审核驳回
     *
     * @param formId  表单ID
     * @param comment 审核意见
     * @return 结果
     */
    @PostMapping("reject")
    @ApiOperation(value = "审核驳回", notes = "审核驳回")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "formId", value = "表单ID", required = true, dataTypeClass = Long.class),
            @ApiImplicitParam(name = "comment", value = "审核意见", dataTypeClass = String.class)
    })
    @SysLog(value = "审核驳回", logType = LogEnumType.UPDATE)
    public BaseResult<String> reject(Long formId, String comment) {
        pcsProcessAppService.approve(formId, comment, PcsOperationEnum.REJECT.getCode());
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
        pcsProcessAppService.transmit(formId, transferUserId, transferUser, PcsOperationEnum.TRANSMIT.getCode());
        return BaseResult.ofSuccess();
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
        return pcsProcessAppService.remind(formId);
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
        return pcsHiExecutionAppService.getOperationForUser(formId);
    }
}
