package com.huake.erp.edm.marketing.exhibition.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionAppService;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionBusinessCardOcrService;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionVisitService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionAppHomeReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionAppPlanPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionAppVisitPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionAppVisitSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionAppVisitUpdateReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitCardOcrReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionAppHomeRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionAppPlanCardRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitCardOcrRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitPageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitSaveRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 展会营销移动端接口。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@RestController
@RequestMapping(ApiUrlConstant.MARKETING_EXHIBITION + "/app")
@Api(tags = "展会营销-移动端")
public class MarketingExhibitionAppController {

    @Resource
    private MarketingExhibitionAppService appService;

    @Resource
    private MarketingExhibitionVisitService visitService;

    @Resource
    private MarketingExhibitionBusinessCardOcrService businessCardOcrService;

    @PostMapping("/home")
    @ApiOperation("首页当前计划和拜访摘要")
    public BaseResult<MarketingExhibitionAppHomeRespVo> home(@RequestBody MarketingExhibitionAppHomeReqVo reqVo) {
        return BaseResult.ofSuccess(appService.home(reqVo));
    }

    @PostMapping("/plan/page")
    @ApiOperation("可见参展计划卡片")
    public BaseResult<Page<MarketingExhibitionAppPlanCardRespVo>> planPage(@RequestBody MarketingExhibitionAppPlanPageReqVo reqVo) {
        return BaseResult.ofSuccess(appService.planPage(reqVo));
    }

    @PostMapping("/visit/page")
    @ApiOperation("当前计划下拜访列表")
    public BaseResult<Page<MarketingExhibitionVisitPageRespVo>> visitPage(@RequestBody MarketingExhibitionAppVisitPageReqVo reqVo) {
        return BaseResult.ofSuccess(appService.visitPage(reqVo));
    }

    @PostMapping("/visit/detail")
    @ApiOperation("移动端拜访详情")
    public BaseResult<MarketingExhibitionVisitDetailRespVo> visitDetail(@RequestBody MarketingExhibitionVisitDetailReqVo reqVo) {
        return BaseResult.ofSuccess(appService.visitDetail(reqVo));
    }

    @PostMapping("/visit/card/ocr/recognize")
    @ApiOperation("移动端名片OCR预识别")
    public BaseResult<MarketingExhibitionVisitCardOcrRespVo> visitCardOcrRecognize(@RequestBody MarketingExhibitionVisitCardOcrReqVo reqVo) {
        return BaseResult.ofSuccess(businessCardOcrService.recognize(reqVo));
    }

    @PostMapping("/visit/save")
    @ApiOperation("移动端新增拜访")
    @SysLog(value = "展会营销移动端-新增拜访记录", logType = LogEnumType.INSERT)
    public BaseResult<MarketingExhibitionVisitSaveRespVo> visitSave(@RequestBody MarketingExhibitionAppVisitSaveReqVo reqVo) {
        return BaseResult.ofSuccess(visitService.saveVisit(reqVo));
    }

    @PostMapping("/visit/update")
    @ApiOperation("移动端编辑拜访")
    @SysLog(value = "展会营销移动端-编辑拜访记录", logType = LogEnumType.UPDATE)
    public BaseResult<MarketingExhibitionVisitSaveRespVo> visitUpdate(@RequestBody MarketingExhibitionAppVisitUpdateReqVo reqVo) {
        return BaseResult.ofSuccess(visitService.updateVisit(reqVo));
    }
}
