package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizPurchaseReportVo;
import com.huake.erp.business.vo.resp.BizPurchaseReportBaseResp;
import com.huake.erp.business.vo.resp.BizPurchaseReportSpuResp;
import com.huake.erp.business.vo.resp.BizPurchaseReportSumResp;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.service.BizPurchaseReportStatisticService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 产品采购分析报表统计（产品采购分析表）
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@RestController
@Api(tags = "产品采购分析报表统计")
@RequestMapping(ApiUrlConstant.REPORT + "purchase")
public class BizPurchaseReportStatisticController {

    @Resource
    private BizPurchaseReportStatisticService reportStatisticService;

    /**
     * 采购汇总统计
     *
     * @param reportVo 查询条件
     * @return #{@link BizPurchaseReportSumResp}
     */
    @ApiOperation("采购汇总统计")
    @PostMapping("sum")
    public BaseResult<BizPurchaseReportSumResp> sum(@RequestBody BizPurchaseReportVo reportVo) {
        return reportStatisticService.sum(reportVo);
    }

    /**
     * 采购报表产品列表
     *
     * @param reportVo 查询条件
     * @return {@link BaseResult }<{@link List }<{@link BizPurchaseReportSpuResp }>>
     */
    @ApiOperation("采购报表产品列表")
    @PostMapping("page")
    public BaseResult<Page<BizPurchaseReportSpuResp>> page(@RequestBody BizPurchaseReportVo reportVo) {
        return BaseResult.ofSuccess(reportStatisticService.pagePurchasePdSpuStatistic(reportVo));
    }

    /**
     * 通过spuId获取sku列表
     *
     * @param reportVo 查询条件
     * @return {@link BaseResult }<{@link List }<{@link BizPurchaseReportSpuResp }>>
     */
    @ApiOperation("采购报表通过spuId获取sku列表")
    @PostMapping("skuList")
    public BaseResult<List<BizPurchaseReportBaseResp>> skuList(@RequestBody BizPurchaseReportVo reportVo) {
        return BaseResult.ofSuccess(reportStatisticService.skuListStatistic(reportVo, null));
    }

    @ApiOperation("采购报表品牌漏斗")
    @PostMapping("funnel/brand")
    public BaseResult<List<DownListVo>> funnelBrand(@RequestBody BizPurchaseReportVo reportVo) {
        return BaseResult.ofSuccess(reportStatisticService.funnelBrand(reportVo));
    }

    /**
     * 通过spuId/skuId获取退货统计
     *
     * @param reportVo 查询条件
     * @return {@link BaseResult }<{@link List }<{@link BizPurchaseReportSpuResp }>>
     */
    @ApiOperation("采购报表供货商漏斗")
    @PostMapping("funnel/supplier")
    public BaseResult<List<DownListVo>> funnelSupplier(@RequestBody BizPurchaseReportVo reportVo) {
        return BaseResult.ofSuccess(reportStatisticService.funnelSupplier(reportVo));
    }

    @ApiOperation("测试获取有权限的产品id-直接查询")
    @PostMapping("getPermissionPdIds")
    public BaseResult<List<Long>> getPermissionPurchasePdIds() {
        return BaseResult.ofSuccess(reportStatisticService.getPermissionPdIds());
    }

    @ApiOperation("测试获取有权限的产品id-分步查询")
    @PostMapping("getPermissionPdIds2")
    public BaseResult<List<Long>> getPermissionPurchasePdIds2() {
        return BaseResult.ofSuccess(reportStatisticService.getPermissionPdIds2());
    }
}
