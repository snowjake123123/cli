package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.WarehousePositionBarcodePrintListReqVo;
import com.huake.erp.model.system.vo.resp.WarehousePositionBarcodeGenerateRespVo;
import com.huake.erp.model.system.vo.resp.WarehousePositionBarcodePrintListRespVo;
import com.huake.erp.system.service.SysWarehousePositionBarcodeService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;

/**
 * 仓库/仓位位置条码管理接口。
 * <p>位置条码独立于产品条码，属于 ERP 仓库/仓位主数据域，用于打印后贴到仓库/仓位货架；
 * 条码 = 对象类型前缀 + 业务编码（仓库 WH、仓位 POS），CODE128 一维条码。</p>
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@RestController
@Api(tags = "仓库-仓位位置条码")
@RequestMapping(ApiUrlConstant.SYSTEM + "warehouse/position-barcode")
public class SysWarehousePositionBarcodeController {

    @Resource
    private SysWarehousePositionBarcodeService sysWarehousePositionBarcodeService;

    /**
     * 历史补齐全部租户仓库/仓位位置条码（一次性迁移动作，可重复执行）。
     * <p>无入参：一次调用同时补齐全部租户的仓库与仓位缺失的条码，条码按各对象自身租户与组织归属生成；
     * 已有条码记录的对象直接跳过；禁用对象补出的条码同为停用。</p>
     *
     * @return 仓库与仓位各自的新建与跳过数量（全租户合计）
     */
    @PostMapping("/generate")
    @ApiOperation(value = "仓库/仓位位置条码历史补齐")
    public BaseResult<WarehousePositionBarcodeGenerateRespVo> backfillBarcodes() {
        return sysWarehousePositionBarcodeService.backfillBarcodes();
    }

    /**
     * 按仓库/仓位勾选分页查询可打印位置条码列表。
     *
     * @param req 打印列表请求
     * @return 位置条码打印列表分页
     */
    @PostMapping("/print-list")
    @ApiOperation(value = "仓库/仓位位置条码打印列表")
    public BaseResult<Page<WarehousePositionBarcodePrintListRespVo>> pagePrintableBarcodes(
            @Validated @RequestBody WarehousePositionBarcodePrintListReqVo req) {
        return sysWarehousePositionBarcodeService.pagePrintableBarcodes(req);
    }

    /**
     * 下载仓库/仓位位置条码标签 PDF：入参与打印列表一致，PDF 内容为 CODE128 位置条码标签。
     *
     * @param req      打印列表请求（objectType 1仓库 2仓位 + objectIds，分页参数忽略）
     * @param response HTTP 响应，直接写入 PDF 文件流
     */
    @PostMapping("/print/download/pdf")
    @ApiOperation(value = "仓库/仓位位置条码打印PDF下载")
    public void printDownloadPdf(@Validated @RequestBody WarehousePositionBarcodePrintListReqVo req,
            HttpServletResponse response) {
        sysWarehousePositionBarcodeService.downloadPrintPdf(req, response);
    }
}
