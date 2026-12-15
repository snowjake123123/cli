package com.huake.erp.edm.marketing.exhibition.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.marketing.exhibition.service.MarketingExhibitionPlanService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanPageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanSaveRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanSubmitRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 参展计划接口。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@RestController
@RequestMapping(ApiUrlConstant.MARKETING_EXHIBITION + "/plan")
@Api(tags = "展会营销-参展计划")
public class MarketingExhibitionPlanController {

    @Resource
    private MarketingExhibitionPlanService planService;

    @PostMapping("/page")
    @ApiOperation("计划分页")
    public BaseResult<Page<MarketingExhibitionPlanPageRespVo>> page(@RequestBody MarketingExhibitionPlanPageReqVo reqVo) {
        return BaseResult.ofSuccess(planService.pageQuery(reqVo));
    }

    @PostMapping("/ownerFunnel")
    @ApiOperation("负责人漏斗")
    public BaseResult<Page<UserIdName>> ownerFunnel(@RequestBody MarketingExhibitionPlanPageReqVo reqVo) {
        return BaseResult.ofSuccess(planService.ownerFunnel(reqVo));
    }

    @PostMapping("/detail")
    @ApiOperation(value = "计划详情", response = MarketingExhibitionPlanDetailRespVo.class)
    public BaseResult<MarketingExhibitionPlanDetailRespVo> detail(@RequestBody MarketingExhibitionPlanDetailReqVo reqVo) {
        return BaseResult.ofSuccess(planService.detail(reqVo));
    }

    @PostMapping("/base/{id}")
    @ApiOperation(value = "计划基础信息")
    public BaseResult<MarketingExhibitionPlanDetailRespVo> base(@PathVariable Long id) {
        return BaseResult.ofSuccess(planService.getPlanBase(id));
    }

    @PostMapping("/save")
    @ApiOperation("新增/编辑草稿")
    @SysLog(value = "展会营销-参展计划保存草稿", logType = LogEnumType.UPSERT)
    public BaseResult<MarketingExhibitionPlanSaveRespVo> save(@RequestBody MarketingExhibitionPlanSaveReqVo reqVo) {
        return BaseResult.ofSuccess(planService.saveDraft(reqVo));
    }

    @PostMapping("/submit")
    @ApiOperation("提交审批")
    @SysLog(value = "展会营销-参展计划提交审批", logType = LogEnumType.UPDATE)
    public BaseResult<MarketingExhibitionPlanSubmitRespVo> submit(@RequestBody MarketingExhibitionPlanSaveReqVo reqVo) {
        return BaseResult.ofSuccess(planService.submit(reqVo));
    }

    @PostMapping("/delete")
    @ApiOperation("删除草稿")
    @SysLog(value = "展会营销-参展计划删除", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody MarketingExhibitionPlanDeleteReqVo reqVo) {
        return BaseResult.ofSuccess(planService.deletePlan(reqVo));
    }

    @PostMapping("/delete/check")
    @ApiOperation("删除草稿校验")
    @SysLog(value = "展会营销-参展计划删除校验", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteCheck(@RequestBody MarketingExhibitionPlanDeleteReqVo reqVo) {
        return planService.deleteCheck(reqVo);
    }

}
