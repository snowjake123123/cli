package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.customs.vo.req.CustomsAllocationPageReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsAllocationSaveReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationDetailReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationImportReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationPageReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationRemarkUpdateReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationRematchReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationTradeModeVo;
import com.huake.erp.fms.customs.vo.req.CustomsImportDetailPageReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsManualMatchSaveReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsManualSalesOrderPageReqVo;
import com.huake.erp.fms.customs.vo.resp.CustomsDeclarationDetailRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsDeclarationPageRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsImportDetailRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsManualMatchRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsManualSalesOrderRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsSalesOrderGroupRespVo;
import com.huake.erp.fms.service.customs.FmsTaxRefundCustomsImportDetailService;
import com.huake.erp.fms.service.customs.FmsTaxRefundCustomsImportService;
import com.huake.erp.fms.service.customs.FmsTaxRefundCustomsService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 电子报关单接口。
 */
@RestController
@Api(tags = "电子报关单")
@RequestMapping(ApiUrlConstant.FMS + "taxRefund/customsDeclaration")
public class FmsTaxRefundCustomsDeclarationController {
    @Resource
    private FmsTaxRefundCustomsService customsService;
    @Resource
    private FmsTaxRefundCustomsImportService importService;
    @Resource
    private FmsTaxRefundCustomsImportDetailService importDetailService;

    @PostMapping("/page")
    @ApiOperation("电子报关单分页")
    public BaseResult<Page<CustomsDeclarationPageRespVo>> page(@Valid @RequestBody CustomsDeclarationPageReqVo req) {
        return BaseResult.ofSuccess(customsService.page(req));
    }

    @PostMapping("/funnel/customer")
    @ApiOperation("客户漏斗")
    public BaseResult<Page<DownListVo>> customerFunnel(@Valid @RequestBody CustomsDeclarationPageReqVo req) {
        return BaseResult.ofSuccess(customsService.customerFunnel(req));
    }

    @PostMapping("/funnel/salesPrepared")
    @ApiOperation("销售制单人漏斗")
    public BaseResult<Page<DownListVo>> salesPreparedFunnel(@Valid @RequestBody CustomsDeclarationPageReqVo req) {
        return BaseResult.ofSuccess(customsService.salesPreparedFunnel(req));
    }

    @PostMapping("/funnel/tradeMode")
    @ApiOperation("贸易方式漏斗")
    public BaseResult<Page<CustomsDeclarationTradeModeVo>> tradeModeFunnel(@Valid @RequestBody CustomsDeclarationPageReqVo req) {
        return BaseResult.ofSuccess(customsService.tradeModeFunnel(req));
    }

    @PostMapping("/funnel/createUser")
    @ApiOperation("创建人漏斗")
    public BaseResult<Page<SysUserListVo>> createUserFunnel(@Valid @RequestBody CustomsDeclarationPageReqVo req) {
        return BaseResult.ofSuccess(customsService.createUserFunnel(req));
    }

    @PostMapping("/manualMatch/salesOrder/page")
    @ApiOperation("手动匹配销售订单分页")
    public BaseResult<Page<CustomsManualSalesOrderRespVo>> manualSalesOrderPage(@Valid @RequestBody CustomsManualSalesOrderPageReqVo req) {
        return BaseResult.ofSuccess(customsService.manualSalesOrderPage(req));
    }

    @PostMapping("/manualMatch/save")
    @ApiOperation("手动匹配销售订单")
    @SysLog(value = "手动匹配电子报关单销售订单", logType = LogEnumType.UPDATE)
    public BaseResult<CustomsManualMatchRespVo> manualMatch(@Valid @RequestBody CustomsManualMatchSaveReqVo req) {
        return customsService.manualMatch(req);
    }

    @PostMapping("/import")
    @ApiOperation("导入电子报关单 XML")
    @SysLog(value = "导入电子报关单", logType = LogEnumType.UPSERT)
    public BaseResult<ImportProcess> importXml(@Valid @RequestBody CustomsDeclarationImportReqVo req) {
        return importService.importXml(req);
    }

    @PostMapping("/import/skip-detail/page")
    @ApiOperation("导入跳过及失败明细")
    public BaseResult<Page<CustomsImportDetailRespVo>> importDetail(@Valid @RequestBody CustomsImportDetailPageReqVo req) {
        return BaseResult.ofSuccess(importDetailService.page(req, SecurityUtil.getUser().getOrgId()));
    }

    @PostMapping("/detail")
    @ApiOperation("电子报关单详情")
    public BaseResult<CustomsDeclarationDetailRespVo> detail(@Valid @RequestBody CustomsDeclarationDetailReqVo req) {
        return BaseResult.ofSuccess(customsService.detail(req));
    }

    @PostMapping("/rematch")
    @ApiOperation("批量重新匹配")
    public BaseResult<Object> rematch(@Valid @RequestBody CustomsDeclarationRematchReqVo req) {
        return customsService.rematch(req);
    }

    @PostMapping("/allocation/page")
    @ApiOperation("配单明细")
    public BaseResult<Page<CustomsSalesOrderGroupRespVo>> allocationPage(@Valid @RequestBody CustomsAllocationPageReqVo req) {
        return BaseResult.ofSuccess(customsService.allocationPage(req));
    }

    @PostMapping("/allocation/save")
    @ApiOperation("保存配单明细")
    @SysLog(value = "保存电子报关单配单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> saveAllocation(@Valid @RequestBody CustomsAllocationSaveReqVo req) {
        return customsService.saveAllocation(req);
    }

    @PostMapping("/remark/update")
    @ApiOperation("修改电子报关单备注")
    @SysLog(value = "修改电子报关单备注", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateRemark(@Valid @RequestBody CustomsDeclarationRemarkUpdateReqVo req) {
        return customsService.updateRemark(req);
    }
}
