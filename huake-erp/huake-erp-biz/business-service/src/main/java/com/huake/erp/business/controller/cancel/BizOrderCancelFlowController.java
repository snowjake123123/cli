package com.huake.erp.business.controller.cancel;

import com.huake.erp.business.entity.cancel.BizOrderCancelFlow;
import com.huake.erp.business.service.cancel.BizOrderCancelFlowService;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelApprovalVo;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelCheckReqVo;
import com.huake.erp.business.vo.req.cancel.BizOrderCancelReqVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 订单变更发起记录(BizOrderCancelFlow)表控制层
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@RestController
@Api(tags = "订单变更发起记录")
@RequestMapping(ApiUrlConstant.BIZ + "order")
public class BizOrderCancelFlowController {

    /**
     * 服务对象
     */
    @Resource
    private BizOrderCancelFlowService bizOrderCancelFlowService;


    /**
     * 订单发起作废
     *
     * @param checkReqVo 订单信息
     * @return 是否可以发起
     */
    @ApiOperation("校验订单是否可以发起作废")
    @PostMapping("cancel/check")
    public BaseResult<BizOrderCancelFlow> checkCancel(@Validated @RequestBody BizOrderCancelCheckReqVo checkReqVo) {
        return bizOrderCancelFlowService.doCheckCancel(checkReqVo);
    }

    /**
     * 校验销售订单是否收款
     *
     * @param checkReqVo 订单信息
     * @return 是否可以发起
     */
    @ApiOperation("校验销售订单是否收款")
    @PostMapping("cancel/check/collection")
    public BaseResult<Object> checkCollection(@Validated @RequestBody BizOrderCancelCheckReqVo checkReqVo) {
        return bizOrderCancelFlowService.checkCollection(checkReqVo);
    }

    /**
     * 订单发起作废
     *
     * @param cancelReqVo 作废订单参数
     * @return 是否发起成功
     */
    @ApiOperation("订单发起作废")
    @PostMapping("cancel/start")
    @SysLog(value = "订单发起作废", logType = LogEnumType.INSERT)
    public BaseResult<BizOrderCancelFlow> cancelStart(@Validated @RequestBody BizOrderCancelReqVo cancelReqVo) {
        return bizOrderCancelFlowService.cancelStart(cancelReqVo);
    }


    /**
     * 审核作废待办
     *
     * @param approvalVo 作废订单参数
     * @return 是否审核成功
     */
    @ApiOperation("审核作废待办")
    @PostMapping("cancel/approval")
    @SysLog(value = "审核作废待办", logType = LogEnumType.INSERT)
    public BaseResult<Object> cancelApproval(@Validated @RequestBody BizOrderCancelApprovalVo approvalVo) {
        return bizOrderCancelFlowService.cancelApproval(approvalVo);
    }


    /**
     * 订单撤回
     *
     * @param checkReqVo 订单信息
     */
    @ApiOperation("订单撤回")
    @PostMapping("revoke/start")
    @SysLog(value = "订单撤回", logType = LogEnumType.INSERT)
    public BaseResult<Object> revoke(@Validated @RequestBody BizOrderCancelCheckReqVo checkReqVo) {
        return bizOrderCancelFlowService.revokeStart(checkReqVo);
    }

    /**
     * 校验订单是否可以撤回
     *
     * @param checkReqVo 订单信息
     * @return 是否可以撤回
     */
    @ApiOperation("校验订单是否可以撤回")
    @PostMapping("revoke/check")
    public BaseResult<Object> checkRevoke(@Validated @RequestBody BizOrderCancelCheckReqVo checkReqVo) {
        return bizOrderCancelFlowService.doCheckRevoke(checkReqVo);
    }


    /**
     * 校验订单是否可以关闭
     *
     * @param checkReqVo 订单信息
     */
    @ApiOperation("校验订单是否可以关闭")
    @PostMapping("close/check")
    public BaseResult<BizOrderCancelFlow> closeCheck(@Validated @RequestBody BizOrderCancelCheckReqVo checkReqVo) {
        return bizOrderCancelFlowService.doCheckClose(checkReqVo);
    }


    /**
     * 订单关闭
     *
     * @param reqVo 订单信息
     */
    @ApiOperation("订单关闭")
    @PostMapping("close/start")
    @SysLog(value = "订单关闭", logType = LogEnumType.INSERT)
    public BaseResult<BizOrderCancelFlow> close(@Validated @RequestBody BizOrderCancelReqVo reqVo) {
        return bizOrderCancelFlowService.closeStart(reqVo);
    }


    /**
     * 审核关闭待办
     *
     * @param approvalVo 关闭订单参数
     * @return 是否审核成功
     */
    @ApiOperation("审核关闭待办")
    @PostMapping("close/approval")
    @SysLog(value = "审核关闭待办", logType = LogEnumType.INSERT)
    public BaseResult<Object> closeApproval(@Validated @RequestBody BizOrderCancelApprovalVo approvalVo) {
        return bizOrderCancelFlowService.closeApproval(approvalVo);
    }

    /**
     * 订单撤回作废校验
     *
     * @param checkReqVo 订单信息
     * @return 是否可以发起
     */
    @ApiOperation("校验订单是否可以撤回作废")
    @PostMapping("revokeCancel/check")
    public BaseResult<Object> checkRevokeCancel(@Validated @RequestBody BizOrderCancelCheckReqVo checkReqVo) {
        return bizOrderCancelFlowService.doCheckRevokeCancel(checkReqVo);
    }


    /**
     * 订单撤回作废
     *
     * @param cancelReqVo 撤回作废订单参数
     * @return 是否发起成功
     */
    @ApiOperation("订单撤回作废")
    @PostMapping("revokeCancel/start")
    @SysLog(value = "订单撤回作废", logType = LogEnumType.INSERT)
    public BaseResult<Object> revokeCancel(@Validated @RequestBody BizOrderCancelCheckReqVo cancelReqVo) {
        return bizOrderCancelFlowService.revokeCancel(cancelReqVo);
    }

    /**
     * 订单撤回关闭校验
     *
     * @param checkReqVo 订单信息
     * @return 是否可以发起
     */
    @ApiOperation("校验订单撤回关闭校验")
    @PostMapping("revokeClose/check")
    public BaseResult<Object> checkRevokeClose(@Validated @RequestBody BizOrderCancelCheckReqVo checkReqVo) {
        return bizOrderCancelFlowService.doCheckRevokeClose(checkReqVo);
    }

    /**
     * 订单撤回关闭
     *
     * @param cancelReqVo 订单撤回关闭参数
     * @return 是否发起成功
     */
    @ApiOperation("订单撤回关闭")
    @PostMapping("revokeClose/start")
    @SysLog(value = "订单撤回关闭", logType = LogEnumType.INSERT)
    public BaseResult<Object> revokeClose(@Validated @RequestBody BizOrderCancelCheckReqVo cancelReqVo) {
        return bizOrderCancelFlowService.revokeClose(cancelReqVo);
    }
}

