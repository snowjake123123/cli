package com.huake.erp.workflow.controller.app;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.vo.req.PcsDoneListReq;
import com.huake.erp.model.workflow.vo.req.PcsMyApplyListReq;
import com.huake.erp.model.workflow.vo.req.PcsTodoListReq;
import com.huake.erp.model.workflow.vo.resp.PcsSourceBillTypeResp;
import com.huake.erp.workflow.service.PcsExecutionFunnelService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * app审批处理
 *
 * @author heyangyang
 * @since 2025-01-07
 */
@RestController
@Api(tags = "app端流程实例")
@RequestMapping(ApiUrlConstant.WORKFLOW_APP + "v1/execution/funnel")
public class PcsExecutionFunnelAppController {

    @Resource
    private PcsExecutionFunnelService pcsExecutionFunnelService;

    /**
     * 查询待办任务列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    @PostMapping("list/todo")
    @ApiOperation(value = "查询待办单据", notes = "查询待办单据")
    public BaseResult<List<PcsSourceBillTypeResp>> listTodo(@RequestBody PcsTodoListReq req) {
        return pcsExecutionFunnelService.listTodo(req);
    }

    /**
     * 查询已办任务列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    @PostMapping("list/done")
    @ApiOperation(value = "查询已办任务", notes = "查询已办任务")
    public BaseResult<List<PcsSourceBillTypeResp>> listDone(@RequestBody PcsDoneListReq req) {
        return pcsExecutionFunnelService.listDone(req);
    }

    /**
     * 查询我的申请列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    @PostMapping("list/my_apply")
    @ApiOperation(value = "查询我的申请", notes = "查询我的申请")
    public BaseResult<List<PcsSourceBillTypeResp>> listMyApply(@RequestBody PcsMyApplyListReq req) {
        return pcsExecutionFunnelService.listMyApply(req);
    }
}
