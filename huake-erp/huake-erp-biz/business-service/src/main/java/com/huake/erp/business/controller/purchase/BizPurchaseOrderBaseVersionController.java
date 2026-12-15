package com.huake.erp.business.controller.purchase;

import com.huake.erp.business.service.purchase.BizPurchaseOrderBaseVersionService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.change.WmsEntryChangeService;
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
 * 采购订单基础信息快照表
 *
 * @author heyangyang
 * @since 2026-03-02
 */

@Api(tags = "采购订单基础信息变更单")
@RestController
@RequestMapping(BIZ + "purchase/order/base/version")
public class BizPurchaseOrderBaseVersionController {

    @Resource
    private BizPurchaseOrderBaseVersionService bizPurchaseOrderBaseVersionService;
    @Resource
    private WmsEntryChangeService wmsEntryChangeService;

    @PostMapping("edit")
    @SysLog(value = "采购订单基础信息修改", logType = LogEnumType.UPDATE)
    @ApiOperation("采购订单基础信息修改")
    public BaseResult<Void> edit(@Validated @RequestBody EditPartialVo partialVo) {
        return bizPurchaseOrderBaseVersionService.edit(partialVo);
    }

    @PostMapping("edit/check/currency")
    @SysLog(value = "采购订单币别修改校验", logType = LogEnumType.QUERY)
    @ApiOperation("采购订单币别修改校验")
    public BaseResult<Void> checkCurrency(@Validated @RequestBody EditPartialVo partialVo) {
        wmsEntryChangeService.checkEditCurrency(partialVo);
        return BaseResult.ofSuccess();
    }
}
