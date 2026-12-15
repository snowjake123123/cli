package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.fms.declaration.vo.req.ArrivalDetailReqVo;
import com.huake.erp.fms.declaration.vo.req.DeclarationBatchDeleteReqVo;
import com.huake.erp.fms.declaration.vo.req.DeclarationBatchDetailReqVo;
import com.huake.erp.fms.declaration.vo.req.DeclarationBatchPageReqVo;
import com.huake.erp.fms.declaration.vo.req.DeclarationItemPageReqVo;
import com.huake.erp.fms.declaration.vo.req.WriteOffDeleteReqVo;
import com.huake.erp.fms.declaration.vo.req.WriteOffReceiptPageReqVo;
import com.huake.erp.fms.declaration.vo.req.WriteOffSaveReqVo;
import com.huake.erp.fms.declaration.vo.resp.ArrivalDetailRespVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationBatchDetailRespVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationBatchRespVo;
import com.huake.erp.fms.declaration.vo.resp.DeclarationItemRespVo;
import com.huake.erp.fms.declaration.vo.resp.WriteOffReceiptCandidateRespVo;
import com.huake.erp.fms.service.declaration.FmsTaxRefundDeclarationImportService;
import com.huake.erp.fms.service.declaration.FmsTaxRefundDeclarationService;
import com.huake.erp.fms.service.declaration.FmsTaxRefundWriteOffService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.io.IOException;
import java.util.List;

/**
 * 退税申报单接口。
 */
@RestController
@Api(tags = "退税申报单")
@RequestMapping(ApiUrlConstant.FMS + "taxRefund/declaration")
public class FmsTaxRefundDeclarationController {

    @Resource
    private FmsTaxRefundDeclarationService declarationService;
    @Resource
    private FmsTaxRefundDeclarationImportService declarationImportService;
    @Resource
    private FmsTaxRefundWriteOffService writeOffService;



    @PostMapping("/import")
    @ApiOperation("导入退税申报表")
    @SysLog(value = "导入退税申报表", logType = LogEnumType.UPSERT)
    public BaseResult<ImportProcess> importList(@RequestParam("file") MultipartFile file) throws IOException {
        return declarationImportService.importList(file);
    }

    @PostMapping("/page")
    @ApiOperation("退税申报批次分页")
    public BaseResult<Page<DeclarationBatchRespVo>> page(@Valid @RequestBody DeclarationBatchPageReqVo req) {
        return BaseResult.ofSuccess(declarationService.page(req));
    }

    @PostMapping("/funnel/declarationName")
    @ApiOperation("申报人动态漏斗")
    public BaseResult<Page<DownListVo>> declarationNameFunnel(@Valid @RequestBody DeclarationBatchPageReqVo req) {
        return BaseResult.ofSuccess(declarationService.declarationNameFunnel(req));
    }

    @PostMapping("/detail")
    @ApiOperation("退税申报批次详情")
    public BaseResult<DeclarationBatchDetailRespVo> detail(@Valid @RequestBody DeclarationBatchDetailReqVo req) {
        return BaseResult.ofSuccess(declarationService.detail(req));
    }

    @PostMapping("/delete")
    @ApiOperation("批量删除退税申报批次")
    @SysLog(value = "退税申报批次删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@Valid @RequestBody DeclarationBatchDeleteReqVo req) {
        return declarationService.delete(req);
    }

    @PostMapping("/item/page")
    @ApiOperation("退税申报报关明细分页")
    public BaseResult<Page<DeclarationItemRespVo>> itemPage(@Valid @RequestBody DeclarationItemPageReqVo req) {
        return BaseResult.ofSuccess(declarationService.itemPage(req));
    }

    @PostMapping("/writeOff/arrival/page")
    @ApiOperation("申报明细抽屉-到账明细页签分页")
    public BaseResult<Page<ArrivalDetailRespVo>> arrivalPage(@Valid @RequestBody ArrivalDetailReqVo req) {
        return BaseResult.ofSuccess(writeOffService.arrivalPage(req));
    }

    @PostMapping("/writeOff/receipt/list")
    @ApiOperation("关联收款单弹框-收款单列表")
    public BaseResult<List<WriteOffReceiptCandidateRespVo>> writeOffReceiptList(@Valid @RequestBody WriteOffReceiptPageReqVo req) {
        return BaseResult.ofSuccess(writeOffService.receiptList(req));
    }

    @PostMapping("/writeOff/funnel/receiptor")
    @ApiOperation("关联收款单弹框-收款人动态漏斗")
    public BaseResult<Page<DownListVo>> writeOffReceiptorFunnel(@Valid @RequestBody WriteOffReceiptPageReqVo req) {
        return BaseResult.ofSuccess(writeOffService.receiptorFunnel(req));
    }

    @PostMapping("/writeOff/save")
    @ApiOperation("关联收款单-确定核销")
    @SysLog(value = "退税申报批次核销", logType = LogEnumType.UPSERT)
    public BaseResult<Object> saveWriteOff(@Valid @RequestBody WriteOffSaveReqVo req) {
        return writeOffService.saveWriteOff(req);
    }

    @PostMapping("/writeOff/delete")
    @ApiOperation("关联收款单-批量删除核销流水")
    @SysLog(value = "退税申报批次核销流水删除", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteWriteOff(@Valid @RequestBody WriteOffDeleteReqVo req) {
        return writeOffService.deleteWriteOff(req);
    }
}
