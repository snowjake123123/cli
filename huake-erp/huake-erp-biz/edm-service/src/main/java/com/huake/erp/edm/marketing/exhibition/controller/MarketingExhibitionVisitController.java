package com.huake.erp.edm.marketing.exhibition.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionVisitService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitUpdateReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitArchiveCandidateRespVo;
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
import java.util.List;

/**
 * 拜访记录接口。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@RestController
@RequestMapping(ApiUrlConstant.MARKETING_EXHIBITION + "/visit")
@Api(tags = "展会营销-拜访记录")
public class MarketingExhibitionVisitController {

    @Resource
    private MarketingExhibitionVisitService visitService;

    @PostMapping("/page")
    @ApiOperation("拜访记录分页")
    public BaseResult<Page<MarketingExhibitionVisitPageRespVo>> page(@RequestBody MarketingExhibitionVisitPageReqVo reqVo) {
        return BaseResult.ofSuccess(visitService.pageQuery(reqVo));
    }

    @PostMapping("/findArchiveByName")
    @ApiOperation("根据档案名查询档案类型")
    public BaseResult<List<MarketingExhibitionVisitArchiveCandidateRespVo>> findArchiveByName(@RequestBody KeywordVo reqVo) {
        return BaseResult.ofSuccess(visitService.findArchiveByName(reqVo));
    }

    @PostMapping("/contact/funnel")
    @ApiOperation("联系人漏斗")
    public BaseResult<Page<UserIdName>> contactFunnel(@RequestBody MarketingExhibitionVisitPageReqVo reqVo) {
        return BaseResult.ofSuccess(visitService.contactFunnel(reqVo));
    }

    @PostMapping("/detail")
    @ApiOperation("拜访记录详情")
    public BaseResult<MarketingExhibitionVisitDetailRespVo> detail(@RequestBody MarketingExhibitionVisitDetailReqVo reqVo) {
        return BaseResult.ofSuccess(visitService.detail(reqVo));
    }

    @PostMapping("/save")
    @ApiOperation("新增拜访记录")
    @SysLog(value = "展会营销-新增拜访记录", logType = LogEnumType.INSERT)
    public BaseResult<MarketingExhibitionVisitSaveRespVo> save(@RequestBody MarketingExhibitionVisitSaveReqVo reqVo) {
        return BaseResult.ofSuccess(visitService.saveVisit(reqVo));
    }

    @PostMapping("/update")
    @ApiOperation("编辑拜访记录")
    @SysLog(value = "展会营销-编辑拜访记录", logType = LogEnumType.UPDATE)
    public BaseResult<MarketingExhibitionVisitSaveRespVo> update(@RequestBody MarketingExhibitionVisitUpdateReqVo reqVo) {
        return BaseResult.ofSuccess(visitService.updateVisit(reqVo));
    }

    @PostMapping("/delete")
    @ApiOperation("删除拜访记录")
    @SysLog(value = "展会营销-删除拜访记录", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody MarketingExhibitionVisitDeleteReqVo reqVo) {
        return BaseResult.ofSuccess(visitService.deleteVisit(reqVo));
    }
}
