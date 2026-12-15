package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.WmsCarrierStatisticsService;
import com.huake.erp.wms.vo.req.WmsCarrierStatisticsReqVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsFunnelRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsSummaryRespVo;
import com.huake.erp.wms.vo.resp.WmsCarrierStatisticsTotalsRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 承运商分析报表的汇总、物流结算明细和动态漏斗接口。
 *
 * @author lwk
 * @since 2026-11-03
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiUrlConstant.WMS + "carrier/statistics")
@Api(tags = "承运商分析报表")
public class WmsCarrierStatisticsController {

    private final WmsCarrierStatisticsService service;

    /**
     * 分页查询承运商汇总表。
     *
     * @param request 列表条件
     * @return 承运商汇总分页
     */
    @PostMapping("/page")
    @ApiOperation("查询承运商分析报表列表")
    public BaseResult<Page<WmsCarrierStatisticsSummaryRespVo>> page(@RequestBody WmsCarrierStatisticsReqVo request) {
        return BaseResult.ofSuccess(service.summaryPage(request));
    }

    /**
     * 获取汇总卡片及跨页合计。
     *
     * @param request 与列表相同的条件
     * @return 全量合计和组织本位币
     */
    @PostMapping("/total")
    @ApiOperation(value = "查询承运商分析报表顶部统计及底部合计", notes = "跟随主列表全部筛选条件，统计跨页结果，不受分页和排序影响")
    public BaseResult<WmsCarrierStatisticsTotalsRespVo> total(@RequestBody WmsCarrierStatisticsReqVo request) {
        return BaseResult.ofSuccess(service.summaryTotals(request));
    }

    /**
     * 分页查询指定承运商的物流结算单。
     *
     * @param request 列表条件、承运商 ID、无 ID 分组名称及详情追加筛选
     * @return 单据明细分页
     */
    @PostMapping("/detail/page")
    @ApiOperation(value = "查询承运商物流明细列表", notes = "有 ID 按 carrierId 查询；carrierId=-99 时必须同时传 carrierName，空名称传空字符串")
    public BaseResult<Page<WmsCarrierStatisticsDetailRespVo>> detail(@RequestBody WmsCarrierStatisticsReqVo request) {
        return BaseResult.ofSuccess(service.detailPage(request));
    }

    /**
     * 获取当前承运商抽屉筛选范围的跨页合计。
     *
     * @param request 列表条件、承运商 ID、无 ID 分组名称及详情追加筛选
     * @return 全量明细合计
     */
    @PostMapping("/detail/total")
    @ApiOperation(value = "查询承运商物流明细底部合计", notes = "跟随主列表及详情全部筛选条件，统计跨页结果；carrierId=-99 时必须同时传 carrierName，空名称传空字符串")
    public BaseResult<WmsCarrierStatisticsTotalsRespVo> detailTotal(@RequestBody WmsCarrierStatisticsReqVo request) {
        return BaseResult.ofSuccess(service.detailTotals(request));
    }

    /**
     * 分页查询承运商抽屉动态漏斗。
     *
     * @param request 承运商 ID、无 ID 分组名称、漏斗类型及继承列表和详情普通条件的漏斗查询
     * @return 漏斗候选分页
     */
    @PostMapping("/detail/funnel")
    @ApiOperation(value = "查询承运商物流明细筛选项", notes = "仅支持 transport、settlement、source；carrierId=-99 时必须同时传 carrierName，空名称传空字符串")
    public BaseResult<Page<WmsCarrierStatisticsFunnelRespVo>> detailFunnel(@RequestBody WmsCarrierStatisticsReqVo request) {
        return BaseResult.ofSuccess(service.detailFunnelPage(request));
    }
}
