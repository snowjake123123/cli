package com.huake.erp.edm.marketing.exhibition.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionOptionService;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionService;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionSessionService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionDeleteCheckReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionFavoriteSwitchReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMaintainSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionOptionListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSelectPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionDeleteCheckReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionSessionSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionDeleteCheckRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionDeleteRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionFavoriteSwitchRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionFunnelRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMaintainSaveRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionOptionRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSaveRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSelectRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionListRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionSessionSaveRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 展会目录接口。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@RestController
@RequestMapping(ApiUrlConstant.MARKETING_EXHIBITION)
@Api(tags = "展会营销-展会目录")
public class MarketingExhibitionController {

    @Resource
    private MarketingExhibitionService exhibitionService;

    @Resource
    private MarketingExhibitionOptionService optionService;

    @Resource
    private MarketingExhibitionSessionService sessionService;

    @PostMapping("/page")
    @ApiOperation("展会目录分页")
    public BaseResult<Page<MarketingExhibitionPageRespVo>> page(@RequestBody MarketingExhibitionPageReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.page(reqVo));
    }

    @PostMapping("/select/page")
    @ApiOperation("展会下拉分页")
    public BaseResult<Page<MarketingExhibitionSelectRespVo>> selectPage(@RequestBody MarketingExhibitionSelectPageReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.selectPage(reqVo));
    }

    @PostMapping("/category/funnel")
    @ApiOperation("展会类别漏斗")
    public BaseResult<Page<MarketingExhibitionFunnelRespVo>> categoryFunnel(@RequestBody MarketingExhibitionPageReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.categoryFunnel(reqVo));
    }

    @PostMapping("/frequency/funnel")
    @ApiOperation("频次漏斗")
    public BaseResult<Page<MarketingExhibitionFunnelRespVo>> frequencyFunnel(@RequestBody MarketingExhibitionPageReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.frequencyFunnel(reqVo));
    }

    @PostMapping("/option/list")
    @ApiOperation("展会公共选项列表")
    public BaseResult<Page<MarketingExhibitionOptionRespVo>> optionList(@RequestBody MarketingExhibitionOptionListReqVo reqVo) {
        return BaseResult.ofSuccess(optionService.page(reqVo));
    }

    @PostMapping("/save")
    @ApiOperation("新增或编辑展会")
    @SysLog(value = "展会营销-展会目录保存", logType = LogEnumType.UPSERT)
    public BaseResult<MarketingExhibitionSaveRespVo> save(@RequestBody MarketingExhibitionSaveReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.saveExhibition(reqVo));
    }

    @PostMapping("/detail")
    @ApiOperation("展会详情")
    public BaseResult<MarketingExhibitionDetailRespVo> detail(@RequestBody MarketingExhibitionDetailReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.detail(reqVo));
    }

    @PostMapping("/delete/check")
    @ApiOperation("展会删除前检查")
    public BaseResult<MarketingExhibitionDeleteCheckRespVo> deleteCheck(@RequestBody MarketingExhibitionDeleteCheckReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.deleteCheck(reqVo));
    }

    @PostMapping("/delete")
    @ApiOperation("删除展会")
    @SysLog(value = "展会营销-展会目录删除", logType = LogEnumType.DEL)
    public BaseResult<MarketingExhibitionDeleteRespVo> delete(@RequestBody MarketingExhibitionDeleteReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.delete(reqVo));
    }

    @PostMapping("/session/save")
    @ApiOperation("新增或编辑展会届次")
    @SysLog(value = "展会营销-展会届次保存", logType = LogEnumType.UPSERT)
    public BaseResult<MarketingExhibitionSessionSaveRespVo> sessionSave(@RequestBody MarketingExhibitionSessionSaveReqVo reqVo) {
        return BaseResult.ofSuccess(sessionService.saveSession(reqVo));
    }

    @PostMapping("/maintain/save")
    @ApiOperation("维护展会和届次")
    @SysLog(value = "展会营销-展会维护保存", logType = LogEnumType.UPSERT)
    public BaseResult<MarketingExhibitionMaintainSaveRespVo> maintainSave(@RequestBody MarketingExhibitionMaintainSaveReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.maintainSave(reqVo));
    }

    @PostMapping("/session/list")
    @ApiOperation("展会届次列表")
    public BaseResult<List<MarketingExhibitionSessionListRespVo>> sessionList(@RequestBody MarketingExhibitionSessionListReqVo reqVo) {
        return BaseResult.ofSuccess(sessionService.listSessions(reqVo));
    }

    @PostMapping("/session/detail")
    @ApiOperation("展会届次详情")
    public BaseResult<MarketingExhibitionSessionDetailRespVo> sessionDetail(@RequestBody MarketingExhibitionSessionDetailReqVo reqVo) {
        return BaseResult.ofSuccess(sessionService.detail(reqVo));
    }

    @PostMapping("/session/delete/check")
    @ApiOperation("展会届次删除前检查")
    public BaseResult<Boolean> sessionDeleteCheck(@RequestBody MarketingExhibitionSessionDeleteCheckReqVo reqVo) {
        return BaseResult.ofSuccess(sessionService.deleteCheck(reqVo));
    }

    @PostMapping("/session/delete")
    @ApiOperation("删除展会届次")
    @SysLog(value = "展会营销-展会届次删除", logType = LogEnumType.DEL)
    public BaseResult<Boolean> sessionDelete(@RequestBody MarketingExhibitionSessionDeleteReqVo reqVo) {
        return BaseResult.ofSuccess(sessionService.deleteSession(reqVo));
    }

    @PostMapping("/favorite/switch")
    @ApiOperation("展会星标切换")
    @SysLog(value = "展会营销-展会星标切换", logType = LogEnumType.UPSERT)
    public BaseResult<MarketingExhibitionFavoriteSwitchRespVo> favoriteSwitch(@RequestBody MarketingExhibitionFavoriteSwitchReqVo reqVo) {
        return BaseResult.ofSuccess(exhibitionService.favoriteSwitch(reqVo));
    }
}
