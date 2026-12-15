package com.huake.erp.business.controller.purchase;

import com.huake.erp.business.service.purchase.BizPurchaseOrderFinanceVersionService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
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

import static com.huake.erp.model.base.constants.ApiUrlConstant.BIZ;

/**
 * 采购订单财务相关变更信息
 *
 * @author heyangyang
 * @since 2026-03-02
 */

@Api(tags = "采购订单财务信息变更单")
@RestController
@RequestMapping(BIZ + "purchase/order/finance/version")
public class BizPurchaseOrderFinanceVersionController {

    @Resource
    private BizPurchaseOrderFinanceVersionService bizPurchaseOrderFinanceVersionService;

    @PostMapping("edit")
    @SysLog(value = "采购订单财务信息修改", logType = LogEnumType.UPDATE)
    @ApiOperation("采购订单财务信息修改")
    public BaseResult<Void> edit(@Validated @RequestBody EditPartialVo partialVo) {
        return bizPurchaseOrderFinanceVersionService.edit(partialVo);
    }
}
