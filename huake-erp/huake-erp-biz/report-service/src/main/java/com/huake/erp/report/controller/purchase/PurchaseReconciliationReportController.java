package com.huake.erp.report.controller.purchase;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsInputInvoiceCardDetail;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.service.purchase.PurchaseReconciliationReportService;
import com.huake.erp.report.vo.req.purchase.PurchaseReconciliationReportReqVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationEntryInfoRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationPaymentInfoRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationReportRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 采购对账报表接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-21
 */
@Api(tags = "采购对账报表接口")
@RestController
@RequestMapping(ApiUrlConstant.REPORT + "purchase/reconciliation")
public class PurchaseReconciliationReportController {

    @Resource
    private PurchaseReconciliationReportService purchaseReconciliationReportService;

    /**
     * 获取采购对账报表
     *
     * @param reqVo 请求参数对象，包含获取采购对账报表所需的条件和参数
     * @return 返回包含采购对账报表信息的响应对象，具体数据结构由PurchaseReconciliationReportRespVo定义
     */
    @ApiOperation(value = "获取采购对账报表明细")
    @PostMapping("/list/detail")
    public BaseResult<Page<PurchaseReconciliationDetailRespVo>> getPurchaseReconciliationReportDetail(
            @RequestBody PurchaseReconciliationReportReqVo reqVo) {
        return purchaseReconciliationReportService.getPurchaseReconciliationReportDetail(reqVo);
    }

    /**
     * 获取采购对账报表总计信息
     * 该接口用于计算和返回采购对账报表的总计信息它接收一个请求对象，该对象包含对账报表的筛选条件，
     * 如日期范围、供应商等信息，然后调用服务层方法进行计算，并将计算结果封装在响应对象中返回
     *
     * @param reqVo 采购对账报表请求对象，包含用于筛选对账报表的条件
     * @return 返回一个BaseResult对象，其中包含采购对账报表的总计信息
     */
    @ApiOperation(value = "获取采购对账报表总计")
    @PostMapping("/total")
    public BaseResult<PurchaseReconciliationReportRespVo> getPurchaseReconciliationReportTotal(
            @RequestBody PurchaseReconciliationReportReqVo reqVo) {
        return purchaseReconciliationReportService.getPurchaseReconciliationReportTotal(reqVo);
    }

    /**
     * 获取采购对账报表的付款详细信息
     *
     * @param id 采购对账报表的ID，用于查询特定报表的付款信息
     * @return 返回一个BaseResult对象，其中包含采购对账报表的付款信息列表
     */
    @ApiOperation(value = "获取采购对账报表付款信息")
    @PostMapping("/payment/detail/{id}")
    public BaseResult<List<PurchaseReconciliationPaymentInfoRespVo>> getPaymentDetails(@PathVariable("id") Long id) {
        return purchaseReconciliationReportService.getPaymentDetails(id);
    }

    /**
     * 获取采购对账报表中的入库详情信息
     *
     * @param id 采购对账报表的唯一标识符，用于指定需要查询的报表
     * @return 返回一个包含采购对账入库信息列表的响应对象，用于展示入库详情
     */
    @ApiOperation(value = "获取采购对账报表入库信息")
    @PostMapping("/entry/detail/{id}")
    public BaseResult<List<PurchaseReconciliationEntryInfoRespVo>> getEntryDetails(@PathVariable("id") Long id) {
        return purchaseReconciliationReportService.getEntryDetails(id);
    }

    /**
     * 获取采购对账报表的发票详细信息
     *
     * @param id 发票ID，用于指定需要查询的发票
     * @return 返回包含发票信息的列表，封装在BaseResult中
     */
    @ApiOperation(value = "获取采购对账报表发票信息")
    @PostMapping("/invoice/detail/{id}")
    public BaseResult<List<FmsInputInvoiceCardDetail>> getInvoiceDetails(@PathVariable("id") Long id) {
        return purchaseReconciliationReportService.getInvoiceDetails(id);
    }

    @ApiOperation(value = "制单人漏斗")
    @PostMapping("/funnel/creator")
    public BaseResult<List<DownListVo>> funnelCreator() {
        return purchaseReconciliationReportService.funnelCreator();
    }

    @ApiOperation(value = "采购部门漏斗")
    @PostMapping("/funnel/dept")
    public BaseResult<List<DeptIdName>> funnelDept() {
        return purchaseReconciliationReportService.funnelDept();
    }

    /**
     * 导出
     *
     * @param reqVo 查询条件
     * @return 导入结果
     */
    @ApiOperation("导出")
    @PostMapping("export")
    public BaseResult<Object> excelExport(@RequestBody PurchaseReconciliationReportReqVo reqVo, HttpServletResponse response) {
        return purchaseReconciliationReportService.export(reqVo, response);
    }


}
