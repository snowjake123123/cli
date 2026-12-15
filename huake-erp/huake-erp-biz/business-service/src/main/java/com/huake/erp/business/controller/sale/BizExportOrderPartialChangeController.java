package com.huake.erp.business.controller.sale;

import com.huake.erp.business.service.purchase.BizCostVersionService;
import com.huake.erp.business.service.purchase.BizProductPackSnapshotVersionService;
import com.huake.erp.business.service.sale.BizExportOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizExportOrderCollectionPlanVersionService;
import com.huake.erp.business.service.sale.BizExportOrderFinanceVersionService;
import com.huake.erp.business.service.sale.BizExportOrderProductVersionService;
import com.huake.erp.business.service.sale.BizExportOrderTradeVersionService;
import com.huake.erp.business.service.sale.BizOrderDefinitionVersionService;
import com.huake.erp.business.service.sale.BizSaleOrderChangeService;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizProductPackEditVo;
import com.huake.erp.business.vo.req.sale.BizPartialCommonDelReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderBaseAddVo;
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
 * 出口变更单局部保存
 *
 * @author heyangyang
 * @since 2026-03-16
 */

@Api(tags = "销售出口订单变更单")
@RestController
@RequestMapping(BIZ + "order/export/change")
public class BizExportOrderPartialChangeController {

    @Resource
    private BizSaleOrderChangeService bizSaleOrderChangeService;
    @Resource
    private BizExportOrderBaseVersionService bizExportOrderBaseVersionService;
    @Resource
    private BizExportOrderProductVersionService bizExportOrderProductVersionService;
    @Resource
    private BizCostVersionService bizCostVersionService;
    @Resource
    private BizExportOrderCollectionPlanVersionService bizExportOrderCollectionPlanVersionService;
    @Resource
    private BizExportOrderFinanceVersionService bizExportOrderFinanceVersionService;
    @Resource
    private BizExportOrderTradeVersionService bizExportOrderTradeVersionService;
    @Resource
    private BizOrderDefinitionVersionService bizOrderDefinitionVersionService;
    @Resource
    private BizProductPackSnapshotVersionService bizProductPackSnapshotVersionService;

    @ApiOperation("变更单本单的数据调整")
    @PostMapping("")
    @SysLog(value = "变更单本单的数据调整", logType = LogEnumType.UPDATE)
    public BaseResult<Void> updatePartial(@Validated @RequestBody EditPartialVo partialVo) {
        return bizSaleOrderChangeService.updatePartial(partialVo);
    }

    @ApiOperation("变更单出口订单的数据调整")
    @PostMapping("/base/partial")
    @SysLog(value = "变更单出口订单的数据调整", logType = LogEnumType.UPDATE)
    public BaseResult<Void> updatePartialBase(@Validated @RequestBody EditPartialVo partialVo) {
        return bizExportOrderBaseVersionService.updatePartialBase(partialVo);
    }

    @ApiOperation("变更单出口订单的产品数据调整")
    @PostMapping("/product/partial")
    @SysLog(value = "变更单出口订单的产品数据调整", logType = LogEnumType.UPDATE)
    public BaseResult<Void> updatePartialProduct(@Validated @RequestBody EditPartialVo partialVo) {
        return bizExportOrderProductVersionService.updatePartialProduct(partialVo);
    }

    @ApiOperation("变更单出口订单的产品信息删除")
    @PostMapping("/product/delete")
    @SysLog(value = "变更单出口订单的产品信息删除", logType = LogEnumType.DEL)
    public BaseResult<Void> deleteProduct(@Validated @RequestBody BizPartialCommonDelReqVo reqVo) {
        return bizExportOrderProductVersionService.deleteExportOrderProduct(reqVo);
    }

    @PostMapping("product/pack/partial")
    @SysLog(value = "修改产品包装方式", logType = LogEnumType.UPDATE)
    @ApiOperation("修改产品包装方式")
    public BaseResult<Long> editPack(@RequestBody BizProductPackEditVo productPackEditVo) {
        return bizExportOrderProductVersionService.editPack(productPackEditVo);
    }

    @PostMapping("/product/pack/data/partial")
    @SysLog(value = "修改产品包装数据", logType = LogEnumType.UPDATE)
    @ApiOperation("修改产品包装数据")
    public BaseResult<Void> editPackData(@RequestBody EditPartialVo partialVo) {
        return bizProductPackSnapshotVersionService.editExportPackData(partialVo);
    }


    @ApiOperation("变更单出口订单的费用信息增加")
    @PostMapping("/cost/add")
    @SysLog(value = "变更单出口订单的费用信息增加", logType = LogEnumType.INSERT)
    public BaseResult<Long> addCost(@Validated @RequestBody BizSaleOrderBaseAddVo bizSaleOrderBaseAddVo) {
        return bizCostVersionService.addExportCost(bizSaleOrderBaseAddVo);
    }

    @ApiOperation("变更单出口订单的费用信息编辑")
    @PostMapping("/cost/partial")
    @SysLog(value = "变更单出口订单的费用信息编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Void> updatePartialCost(@Validated @RequestBody EditPartialVo partialVo) {
        return bizCostVersionService.updatePartialCost(partialVo);
    }

    @ApiOperation("变更单出口订单的费用信息删除")
    @PostMapping("/cost/delete")
    @SysLog(value = "变更单出口订单的费用信息删除", logType = LogEnumType.DEL)
    public BaseResult<Void> deleteCost(@Validated @RequestBody BizPartialCommonDelReqVo reqVo) {
        return bizCostVersionService.deleteExportOrderCost(reqVo);
    }

    @ApiOperation("变更单出口订单的交易信息更新")
    @PostMapping("/trade/partial")
    @SysLog(value = "变更单出口订单的交易信息更新", logType = LogEnumType.UPDATE)
    public BaseResult<Void> updatePartialTrade(@Validated @RequestBody EditPartialVo partialVo) {
        return bizExportOrderTradeVersionService.updatePartialTrade(partialVo);
    }

    @ApiOperation("变更单出口订单的财务信息更新")
    @PostMapping("/finance/partial")
    @SysLog(value = "变更单出口订单的财务信息更新", logType = LogEnumType.UPDATE)
    public BaseResult<Void> updatePartialFinance(@Validated @RequestBody EditPartialVo partialVo) {
        return bizExportOrderFinanceVersionService.updatePartialFinance(partialVo);
    }

    @ApiOperation("变更单出口订单的付款方式新增")
    @PostMapping("/collection/plan/add")
    @SysLog(value = "变更单出口订单的付款方式新增", logType = LogEnumType.INSERT)
    public BaseResult<Long> addCollectionPlan(@Validated @RequestBody BizSaleOrderBaseAddVo bizSaleOrderBaseAddVo) {
        return bizExportOrderCollectionPlanVersionService.addExportOrderCollectionPlan(bizSaleOrderBaseAddVo);
    }

    @ApiOperation("变更单出口订单的付款方式编辑")
    @PostMapping("/collection/plan/partial")
    @SysLog(value = "变更单出口订单的付款方式编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Void> updatePartialCollectionPlan(@Validated @RequestBody EditPartialVo partialVo) {
        return bizExportOrderCollectionPlanVersionService.updatePartialCollectionPlan(partialVo);
    }

    @ApiOperation("变更单出口订单的付款方式删除")
    @PostMapping("/collection/plan/delete")
    @SysLog(value = "变更单出口订单的付款方式删除", logType = LogEnumType.DEL)
    public BaseResult<Void> deleteCollectionPlan(@Validated @RequestBody BizPartialCommonDelReqVo reqVo) {
        return bizExportOrderCollectionPlanVersionService.deleteExportOrderCollectionPlan(reqVo);
    }

    @ApiOperation("变更单出口订单的释义编辑")
    @PostMapping("/definition/partial")
    @SysLog(value = "变更单出口订单的释义编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Void> updatePartialDefinition(@Validated @RequestBody EditPartialVo partialVo) {
        return bizOrderDefinitionVersionService.updatePartialDefinition(partialVo);
    }

}
