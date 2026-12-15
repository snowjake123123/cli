package com.huake.erp.fms.controller;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.service.cancel.FmsPaymentApplyBillCancelService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 财务修复数据临时专用
 *
 * @author xiaokang
 * @since 2026-02-06
 */
@Api(tags = "财务修复数据临时专用")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "temp/repair/data")
public class FmsTempController {

    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Resource
    private FmsPaymentApplyBillCancelService paymentApplyBillCancelService;

    /**
     * 修复因采购撤回后未取消付款申请单审批流数据
     *
     * @param formIds 单据编号
     * @return 结果
     */
    @PostMapping("cancel/paymentApplyBill")
    @ApiOperation(value = "修复因采购撤回后未取消付款申请单审批流数据", notes = "修复因采购撤回后未取消付款申请单审批流数据")
    @SysLog(value = "修复因采购撤回后未取消付款申请单审批流数据", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@RequestBody List<Long> formIds) {
        if (CollUtil.isNotEmpty(formIds)) {
            // 待审核的 取消审核
            List<FmsPaymentApplyBillBase> paymentApplyBillBases = paymentApplyBillService.list(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
                    .in(FmsPaymentApplyBillBase::getBillId, formIds));
            if (CollUtil.isNotEmpty(paymentApplyBillBases)) {
                paymentApplyBillCancelService.cancelProcess(paymentApplyBillBases);
            }
        }
        return BaseResult.ofSuccess();
    }

}
