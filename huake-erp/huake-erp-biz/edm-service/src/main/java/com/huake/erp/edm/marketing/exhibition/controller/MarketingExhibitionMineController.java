package com.huake.erp.edm.marketing.exhibition.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionMineProviderService;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionMineService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMinePageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineProviderDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineProviderDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineProviderSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionMineRemoveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionFunnelRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMinePageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderDeleteRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineProviderSaveRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionMineRemoveRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 我的展会接口。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@RestController
@RequestMapping(ApiUrlConstant.MARKETING_EXHIBITION + "/mine")
@Api(tags = "展会营销-我的展会")
public class MarketingExhibitionMineController {

    @Resource
    private MarketingExhibitionMineService mineService;

    @Resource
    private MarketingExhibitionMineProviderService providerService;

    @PostMapping("/page")
    @ApiOperation("我的展会分页")
    public BaseResult<Page<MarketingExhibitionMinePageRespVo>> page(@RequestBody MarketingExhibitionMinePageReqVo reqVo) {
        return BaseResult.ofSuccess(mineService.page(reqVo));
    }

    /**
     * 查询我的展会国家/城市漏斗。
     *
     * @param reqVo 查询条件
     * @return 漏斗分页
     */
    @PostMapping("/location/funnel")
    @ApiOperation("我的展会国家/城市漏斗")
    public BaseResult<Page<MarketingExhibitionFunnelRespVo>> locationFunnel(
            @RequestBody MarketingExhibitionMinePageReqVo reqVo) {
        return BaseResult.ofSuccess(mineService.locationFunnel(reqVo));
    }

    @PostMapping("/remove")
    @ApiOperation("移出我的展会")
    @SysLog(value = "展会营销-移出我的展会", logType = LogEnumType.DEL)
    public BaseResult<MarketingExhibitionMineRemoveRespVo> remove(@RequestBody MarketingExhibitionMineRemoveReqVo reqVo) {
        return BaseResult.ofSuccess(mineService.remove(reqVo));
    }

    @PostMapping("/provider/list")
    @ApiOperation("我的展会服务商列表")
    public BaseResult<List<MarketingExhibitionMineProviderRespVo>> providerList(@RequestBody MarketingExhibitionMineDetailReqVo reqVo) {
        return BaseResult.ofSuccess(providerService.providerList(reqVo));
    }

    /**
     * 查询我的展会服务商详情。
     *
     * @param reqVo 详情入参
     * @return 服务商详情
     */
    @PostMapping("/provider/detail")
    @ApiOperation("我的展会服务商详情")
    public BaseResult<MarketingExhibitionMineProviderDetailRespVo> providerDetail(
            @RequestBody MarketingExhibitionMineProviderDetailReqVo reqVo) {
        return BaseResult.ofSuccess(providerService.providerDetail(reqVo));
    }

    @PostMapping("/provider/save")
    @ApiOperation("保存我的展会服务商")
    @SysLog(value = "展会营销-我的展会服务商保存", logType = LogEnumType.UPSERT)
    public BaseResult<MarketingExhibitionMineProviderSaveRespVo> providerSave(@RequestBody MarketingExhibitionMineProviderSaveReqVo reqVo) {
        return BaseResult.ofSuccess(providerService.saveProvider(reqVo));
    }

    @PostMapping("/provider/delete")
    @ApiOperation("删除我的展会服务商")
    @SysLog(value = "展会营销-我的展会服务商删除", logType = LogEnumType.DEL)
    public BaseResult<MarketingExhibitionMineProviderDeleteRespVo> providerDelete(@RequestBody MarketingExhibitionMineProviderDeleteReqVo reqVo) {
        return BaseResult.ofSuccess(providerService.deleteProvider(reqVo));
    }
}
