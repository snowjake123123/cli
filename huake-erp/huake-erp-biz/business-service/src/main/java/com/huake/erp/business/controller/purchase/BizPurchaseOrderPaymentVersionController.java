package com.huake.erp.business.controller.purchase;

import com.huake.erp.business.service.purchase.BizPurchaseOrderPaymentVersionService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderBaseAddVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

import static com.huake.erp.model.base.constants.ApiUrlConstant.BIZ;

/**
 * 采购订单付款相关变更信息控制层
 *
 * @author heyangyang
 * @since 2026-03-02
 */

@Api(tags = "采购订单付款相关信息变更单")
@RestController
@RequestMapping(BIZ + "purchase/order/payment/version")
public class BizPurchaseOrderPaymentVersionController {

    @Resource
    private BizPurchaseOrderPaymentVersionService bizPurchaseOrderPaymentVersionService;

    @PostMapping("add")
    @SysLog(value = "保存采购订单付款变更单", logType = LogEnumType.INSERT)
    @ApiOperation("保存采购订单付款变更单")
    public BaseResult<Long> add(@Validated @RequestBody BizPurchaseOrderBaseAddVo addVo) {
        return bizPurchaseOrderPaymentVersionService.add(addVo);
    }

    @PostMapping("delete")
    @SysLog(value = "删除采购订单付款变更单", logType = LogEnumType.DEL)
    @ApiOperation("删除采购订单付款变更单")
    public BaseResult<Void> delete(@RequestBody List<Long> ids) {
        return bizPurchaseOrderPaymentVersionService.delete(ids);
    }

    @PostMapping("edit")
    @SysLog(value = "采购订单付款相关信息修改", logType = LogEnumType.UPDATE)
    @ApiOperation("采购订单付款相关信息修改")
    public BaseResult<Void> edit(@Validated @RequestBody EditPartialVo partialVo) {
        return bizPurchaseOrderPaymentVersionService.edit(partialVo);
    }

}
