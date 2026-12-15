package com.huake.erp.wecom.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wecom.service.WecomResignationHandoverService;
import com.huake.erp.wecom.vo.req.ResignationHandoverCreateReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverOperationLogPageReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverPrecheckReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverRetryReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverSuccessorListReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverTaskDetailReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverTaskPageReqVo;
import com.huake.erp.wecom.vo.req.ResignationManagedCustomerPageReqVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverOperationLogRespVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverPrecheckRespVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverTaskRespVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverUserRespVo;
import com.huake.erp.wecom.vo.resp.ResignationManagedCustomerRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 企微离职客户继承管理接口。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@RestController
@Validated
@RequestMapping(ApiUrlConstant.WE_COM + "resignation-handovers")
@Api(tags = "企业微信离职客户继承")
public class WecomResignationHandoverController {

    @Resource
    private WecomResignationHandoverService handoverService;

    @PostMapping("successors/list")
    @ApiOperation("查询在职企微员工接替人列表")
    public BaseResult<List<ResignationHandoverUserRespVo>> listSuccessors(
            @Valid @RequestBody ResignationHandoverSuccessorListReqVo req) {
        return BaseResult.ofSuccess(handoverService.listSuccessors(req));
    }

    @PostMapping("precheck")
    @ApiOperation("预检企微离职客户继承")
    public BaseResult<ResignationHandoverPrecheckRespVo> precheck(@Valid @RequestBody ResignationHandoverPrecheckReqVo req) {
        return BaseResult.ofSuccess(handoverService.precheck(req));
    }

    @PostMapping("managed-customers/page")
    @ApiOperation("分页查询离职企微员工待分配客户")
    public BaseResult<Page<ResignationManagedCustomerRespVo>> pageManagedCustomers(@Valid @RequestBody ResignationManagedCustomerPageReqVo req) {
        return BaseResult.ofSuccess(handoverService.pageManagedCustomers(req));
    }

    @PostMapping("create")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @ApiOperation("创建企微离职客户继承任务")
    @SysLog(value = "创建企微离职客户继承任务", logType = LogEnumType.INSERT)
    public BaseResult<ResignationHandoverTaskRespVo> create(
            @Valid @RequestBody ResignationHandoverCreateReqVo req) {
        return BaseResult.ofSuccess(handoverService.createTask(req));
    }

    @PostMapping("page")
    @ApiOperation("分页查询企微离职客户继承任务")
    public BaseResult<Page<ResignationHandoverTaskRespVo>> page(@Valid @RequestBody ResignationHandoverTaskPageReqVo req) {
        return BaseResult.ofSuccess(handoverService.pageTasks(req));
    }

    @PostMapping("detail")
    @ApiOperation("查询企微离职客户继承任务详情")
    public BaseResult<ResignationHandoverTaskRespVo> detail(@Valid @RequestBody ResignationHandoverTaskDetailReqVo req) {
        return BaseResult.ofSuccess(handoverService.getTask(req));
    }

    @PostMapping("retry")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @ApiOperation("重试企微离职客户继承失败明细")
    @SysLog(value = "重试企微离职客户继承任务", logType = LogEnumType.UPDATE)
    public BaseResult<ResignationHandoverTaskRespVo> retry(@Valid @RequestBody ResignationHandoverRetryReqVo req) {
        return BaseResult.ofSuccess(handoverService.retry(req));
    }

    @PostMapping("operation-logs/page")
    @ApiOperation("分页查询企微离职客户继承操作日志")
    public BaseResult<Page<ResignationHandoverOperationLogRespVo>> pageOperationLogs(@Valid @RequestBody ResignationHandoverOperationLogPageReqVo req) {
        return BaseResult.ofSuccess(handoverService.pageOperationLogs(req));
    }
}
