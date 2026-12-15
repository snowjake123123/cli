package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSalesReconciliationOtherDetailsReqVo;
import com.huake.erp.business.vo.req.BizSalesReconciliationStatisticsReqVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationCollectionDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationOutBoundDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationStatisticsRespVo;
import com.huake.erp.business.vo.resp.report.BizSalesReconciliationStatisticVo;
import com.huake.erp.fms.entity.FmsOutputInvoiceCardDetail;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.BizSalesReconciliationStatisticsService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-04-21
 */
@Api(tags = "销售对账")
@RestController
@RequestMapping(ApiUrlConstant.REPORT + "reconciliation")
public class BizSalesReconciliationStatisticsController {

    @Resource
    private BizSalesReconciliationStatisticsService salesReconciliationStatisticsService;

    @PostMapping("/statistic")
    @ApiOperation("数据合计统计")
    public BaseResult<BizSalesReconciliationStatisticVo> getStatistic(@Validated @RequestBody BizSalesReconciliationStatisticsReqVo reqVo) {
        return BaseResult.ofSuccess(salesReconciliationStatisticsService.getStatistic(reqVo));
    }

    @PostMapping("/sales")
    @ApiOperation(value = "销售对账-分页")
    public BaseResult<Page<BizSalesReconciliationStatisticsRespVo>> salesReconciliation(
            @RequestBody BizSalesReconciliationStatisticsReqVo reqVo) {
        return salesReconciliationStatisticsService.salesReconciliation(reqVo);
    }

    @ApiOperation("制单人列表")
    @GetMapping("/creators")
    public BaseResult<List<SysUser>> creators() {
        return salesReconciliationStatisticsService.creators();
    }


    @ApiOperation("销售部门列表")
    @GetMapping("/depts")
    public BaseResult<List<SysDept>> depts() {
        return salesReconciliationStatisticsService.depts();
    }

    @ApiOperation("收款明细")
    @PostMapping("/collection")
    public BaseResult<Page<BizSalesReconciliationCollectionDetailRespVo>> collectionDetail(@RequestBody BizSalesReconciliationOtherDetailsReqVo reqVo) {
        return salesReconciliationStatisticsService.collectionDetail(reqVo);
    }

    @ApiOperation("出库明细")
    @PostMapping("/outBound")
    public BaseResult<Page<BizSalesReconciliationOutBoundDetailRespVo>> outBoundDetail(@RequestBody BizSalesReconciliationOtherDetailsReqVo reqVo) {
        return salesReconciliationStatisticsService.outBoundDetail(reqVo);
    }

    @ApiOperation("开票明细")
    @PostMapping("/invoice")
    public BaseResult<List<FmsOutputInvoiceCardDetail>> invoiceDetail(@RequestBody BizSalesReconciliationOtherDetailsReqVo reqVo) {
        return salesReconciliationStatisticsService.invoiceDetail(reqVo);
    }

    @PostMapping("/sales/export")
    @ApiOperation(value = "销售对账-导出")
    public BaseResult<Object> invReconciliationExport(@RequestBody BizSalesReconciliationStatisticsReqVo reqVo,
                                                      HttpServletResponse response) {
        return salesReconciliationStatisticsService.salesReconciliationExport(reqVo, response);
    }
}
