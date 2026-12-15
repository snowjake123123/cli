package com.huake.erp.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdBarcodeService;
import com.huake.erp.product.vo.req.PdBarcodeBindReqVo;
import com.huake.erp.product.vo.req.PdBarcodeEnableStatusReqVo;
import com.huake.erp.product.vo.req.PdBarcodePackageOptionReqVo;
import com.huake.erp.product.vo.req.PdBarcodePageReqVo;
import com.huake.erp.product.vo.req.PdBarcodePrintListReqVo;
import com.huake.erp.product.vo.req.PdBarcodeSaveReqVo;
import com.huake.erp.product.vo.req.PdBarcodeSetPrimaryReqVo;
import com.huake.erp.product.vo.req.PdBarcodeSummaryReqVo;
import com.huake.erp.product.vo.resp.PdBarcodeBindRespVo;
import com.huake.erp.product.vo.resp.PdBarcodePackageOptionRespVo;
import com.huake.erp.product.vo.resp.PdBarcodePageRespVo;
import com.huake.erp.product.vo.resp.PdBarcodePrintListRespVo;
import com.huake.erp.product.vo.resp.PdBarcodeSummaryRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 产品条码管理接口。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@RestController
@Api(tags = "产品条码管理")
@RequestMapping(ApiUrlConstant.PRODUCT + "base/barcodes")
public class PdBarcodeController {
    @Resource
    private PdBarcodeService pdBarcodeService;

    @ApiOperation("产品条码分页")
    @PostMapping("/page")
    public BaseResult<Page<PdBarcodePageRespVo>> page(@Validated @RequestBody PdBarcodePageReqVo req) {
        return pdBarcodeService.page(req);
    }

    @ApiOperation("产品条码统计")
    @PostMapping("/summary")
    public BaseResult<PdBarcodeSummaryRespVo> summary(@Validated @RequestBody PdBarcodeSummaryReqVo req) {
        return pdBarcodeService.summary(req);
    }

    @ApiOperation("包装规格候选")
    @PostMapping("/package-options")
    public BaseResult<List<PdBarcodePackageOptionRespVo>> packageOptions(@Validated @RequestBody PdBarcodePackageOptionReqVo req) {
        return pdBarcodeService.packageOptions(req);
    }

    @ApiOperation("新增或更新厂家条码")
    @PostMapping("/save")
    public BaseResult<Void> save(@Validated @RequestBody PdBarcodeSaveReqVo req) {
        return pdBarcodeService.save(req);
    }

    @ApiOperation("手机现场绑定厂家条码")
    @PostMapping("/bind")
    public BaseResult<PdBarcodeBindRespVo> bind(@Validated @RequestBody PdBarcodeBindReqVo req) {
        return pdBarcodeService.bind(req);
    }

    /**
     * 切换产品主条码：非主条码设为主条码，当前主条码取消主条码设置。
     *
     * @param req 主条码切换请求
     * @return 操作结果
     */
    @ApiOperation("切换产品主条码")
    @PostMapping("/set-primary")
    public BaseResult<Void> setPrimary(@Validated @RequestBody PdBarcodeSetPrimaryReqVo req) {
        return pdBarcodeService.setPrimary(req);
    }

    /**
     * 条码启用状态切换：按当前状态取反（启用→停用、停用→启用）。
     *
     * @param req 启用状态切换请求
     * @return 操作结果
     */
    @ApiOperation("条码启用状态切换")
    @PostMapping("/enable-status")
    public BaseResult<Void> enableStatus(@Validated @RequestBody PdBarcodeEnableStatusReqVo req) {
        return pdBarcodeService.enableStatus(req);
    }

    @ApiOperation("产品条码打印列表")
    @PostMapping("/print-list")
    public BaseResult<Page<PdBarcodePrintListRespVo>> printList(@Validated @RequestBody PdBarcodePrintListReqVo req) {
        return pdBarcodeService.printList(req);
    }

    /**
     * 下载产品条码标签 PDF：入参与打印列表一致，PDF 内容为真实条码标签。
     *
     * @param req      打印范围请求（spuIds / skuPdIds 二选一，分页参数忽略）
     * @param response HTTP 响应，直接写入 PDF 文件流
     */
    @ApiOperation("产品条码打印PDF下载")
    @PostMapping("/print/download/pdf")
    public void printDownloadPdf(@Validated @RequestBody PdBarcodePrintListReqVo req, HttpServletResponse response) {
        pdBarcodeService.downloadPrintPdf(req, response);
    }
}
