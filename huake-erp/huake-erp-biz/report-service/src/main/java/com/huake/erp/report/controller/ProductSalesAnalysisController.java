package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.SysBrandFunnelVo;
import com.huake.erp.product.vo.req.ProductSalesAnalysisReqVo;
import com.huake.erp.product.vo.resp.ProductSalesAnalysisRespVo;
import com.huake.erp.product.vo.resp.ProductSalesAnalysisStatisticsRespVo;
import com.huake.erp.report.service.ProductSalesAnalysisService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author huixiao.song
 * @date 2024-10-14
 * @desc
 */
@RestController
@Api(tags = "产品销量分析报表")
@RequestMapping(ApiUrlConstant.REPORT + "product/sales/analysis")
public class ProductSalesAnalysisController {

    @Resource
    private ProductSalesAnalysisService productSalesAnalysisService;

    @ApiOperation("产品销量分析报表-漏斗【品牌】")
    @PostMapping("/funnelBrand")
    public BaseResult<List<SysBrandFunnelVo>> funnelBrand(@RequestBody ProductSalesAnalysisReqVo reqVo) {
        return BaseResult.ofSuccess(productSalesAnalysisService.funnelBrand(reqVo));
    }

    @ApiOperation("产品销量分析报表【分页列表-辅助报价相关】")
    @PostMapping("/pageSupportQuote")
    public BaseResult<List<ProductSalesAnalysisRespVo>> pageSupportQuote(@RequestBody ProductSalesAnalysisReqVo reqVo) {
        return BaseResult.ofSuccess(productSalesAnalysisService.pageSupportQuote(reqVo));
    }

    @ApiOperation("产品销量分析报表【分页列表-主】")
    @PostMapping("/pageMain")
    public BaseResult<Page<ProductSalesAnalysisRespVo>> pageMain(@RequestBody ProductSalesAnalysisReqVo reqVo) {
        return BaseResult.ofSuccess(productSalesAnalysisService.pageMain(reqVo));
    }

    /**
     * 产品销量分析报表【统计数据一】
     * @param reqVo
     */
    @ApiOperation("产品销量分析报表【统计数据一】")
    @PostMapping("/statisticOne")
    public BaseResult<ProductSalesAnalysisStatisticsRespVo> statisticOne(@RequestBody ProductSalesAnalysisReqVo reqVo) {
        return BaseResult.ofSuccess(productSalesAnalysisService.statisticData(reqVo));
    }
}
