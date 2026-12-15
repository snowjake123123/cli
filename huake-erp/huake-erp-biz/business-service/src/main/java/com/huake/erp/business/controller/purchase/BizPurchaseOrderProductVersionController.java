package com.huake.erp.business.controller.purchase;

import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import com.huake.erp.business.service.purchase.BizPurchaseOrderProductVersionService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizProductPackEditVo;
import com.huake.erp.business.vo.req.purchase.BizPurchaseOrderBaseAddVo;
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
import java.util.List;

import static com.huake.erp.model.base.constants.ApiUrlConstant.BIZ;

/**
 * 采购订单产品变更信息
 *
 * @author heyangyang
 * @since 2026-03-02
 */

@Api(tags = "采购订单基础信息变更单")
@RestController
@RequestMapping(BIZ + "purchase/order/product/version")
public class BizPurchaseOrderProductVersionController {

    @Resource
    private BizPurchaseOrderProductVersionService bizPurchaseOrderProductVersionService;
    @Resource
    private WmsEntryChangeService wmsEntryChangeService;

    @PostMapping("pd/edit/check")
    @SysLog(value = "采购订单产品修改校验", logType = LogEnumType.QUERY)
    @ApiOperation("采购订单产品修改校验")
    public BaseResult<Void> checkEditPd(@Validated @RequestBody EditPartialVo partialVo) {
        wmsEntryChangeService.checkEditPd(partialVo);
        return BaseResult.ofSuccess();
    }

    @PostMapping("pd/delete/check")
    @SysLog(value = "采购订单产品删除校验", logType = LogEnumType.QUERY)
    @ApiOperation("采购订单产品删除校验")
    public BaseResult<Void> checkDeletePd(@RequestBody List<Long> deletePurchasePdIds) {
        wmsEntryChangeService.checkDeletePd(deletePurchasePdIds);
        return BaseResult.ofSuccess();
    }

    @PostMapping("add")
    @SysLog(value = "保存采购产品变更单", logType = LogEnumType.INSERT)
    @ApiOperation("保存采购订单产品变更单")
    public BaseResult<Long> add(@Validated @RequestBody BizPurchaseOrderBaseAddVo addVo) {
        return bizPurchaseOrderProductVersionService.add(addVo);
    }

    @PostMapping("delete")
    @SysLog(value = "删除采购订单产品变更单", logType = LogEnumType.DEL)
    @ApiOperation("删除采购订单产品变更单")
    public BaseResult<Void> delete(@RequestBody List<Long> ids) {
        return bizPurchaseOrderProductVersionService.delete(ids);
    }

    @PostMapping("edit")
    @SysLog(value = "修改采购产品变更单信息(产品档案信息除外)", logType = LogEnumType.UPDATE)
    @ApiOperation("修改采购订单产品变更单(产品档案信息除外)")
    public BaseResult<Void> edit(@Validated @RequestBody EditPartialVo partialVo) {
        return bizPurchaseOrderProductVersionService.edit(partialVo);
    }

    @PostMapping("edit/sku")
    @SysLog(value = "修改采购产品变更单信息(产品档案信息)", logType = LogEnumType.UPDATE)
    @ApiOperation("修改采购订单产品变更单(产品档案信息)")
    public BaseResult<Long> editInfo(@RequestBody BizPurchaseOrderProductVersion product) {
        return bizPurchaseOrderProductVersionService.editInfo(product);
    }

    @PostMapping("edit/pack")
    @SysLog(value = "修改产品包装方式", logType = LogEnumType.UPDATE)
    @ApiOperation("修改产品包装方式")
    public BaseResult<Long> editPack(@RequestBody BizProductPackEditVo productPackEditVo) {
        return bizPurchaseOrderProductVersionService.editPack(productPackEditVo);
    }

}
