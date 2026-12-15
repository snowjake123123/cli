package com.huake.erp.edm.marketing.exhibition.controller;

import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionTagService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagDeleteCheckReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagRelationListReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagRelationSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionTagSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagDeleteCheckRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagListRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagRelationListRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionTagSaveRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 展会标签接口。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@RestController
@RequestMapping(ApiUrlConstant.MARKETING_EXHIBITION + "/tag")
@Api(tags = "展会营销-展会标签")
public class MarketingExhibitionTagController {

    @Resource
    private MarketingExhibitionTagService tagService;

    @PostMapping("/list")
    @ApiOperation("当前组织标签列表")
    public BaseResult<List<MarketingExhibitionTagListRespVo>> list(@RequestBody MarketingExhibitionTagListReqVo reqVo) {
        return BaseResult.ofSuccess(tagService.list(reqVo));
    }

    @PostMapping("/save")
    @ApiOperation("保存当前组织标签")
    @SysLog(value = "展会营销-展会标签保存", logType = LogEnumType.UPSERT)
    public BaseResult<MarketingExhibitionTagSaveRespVo> save(@RequestBody MarketingExhibitionTagSaveReqVo reqVo) {
        return BaseResult.ofSuccess(tagService.saveTags(reqVo));
    }

    @PostMapping("/delete/check")
    @ApiOperation("标签删除前检查")
    public BaseResult<MarketingExhibitionTagDeleteCheckRespVo> deleteCheck(@RequestBody MarketingExhibitionTagDeleteCheckReqVo reqVo) {
        return BaseResult.ofSuccess(tagService.deleteCheck(reqVo));
    }

    @PostMapping("/relation/list")
    @ApiOperation("展会标签关系列表")
    public BaseResult<MarketingExhibitionTagRelationListRespVo> relationList(@RequestBody MarketingExhibitionTagRelationListReqVo reqVo) {
        return BaseResult.ofSuccess(tagService.relationList(reqVo));
    }

    @PostMapping("/relation/save")
    @ApiOperation("保存展会标签关系")
    @SysLog(value = "展会营销-展会标签关系保存", logType = LogEnumType.UPSERT)
    public BaseResult<Boolean> relationSave(@RequestBody MarketingExhibitionTagRelationSaveReqVo reqVo) {
        return BaseResult.ofSuccess(tagService.relationSave(reqVo));
    }
}
