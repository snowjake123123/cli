package com.huake.erp.business.controller.purchase;

import com.huake.erp.business.service.purchase.BizPurchaseOrderTradeVersionService;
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
 * 采购订单交易信息变更信息、
 *
 * @author heyangyang
 * @since 2026-03-02
 */

@Api(tags = "采购订单交易信息变更单")
@RestController
@RequestMapping(BIZ + "purchase/order/trade/version")
public class BizPurchaseOrderTradeVersionController {

    @Resource
    private BizPurchaseOrderTradeVersionService bizPurchaseOrderTradeVersionService;


    @PostMapping("edit")
    @SysLog(value = "修改采购交易变更单信息", logType = LogEnumType.UPDATE)
    @ApiOperation("修改采购订单交易变更单")
    public BaseResult<Void> edit(@Validated @RequestBody EditPartialVo partialVo) {
        return bizPurchaseOrderTradeVersionService.edit(partialVo);
    }
}
