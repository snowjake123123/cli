package com.huake.erp.edm.controller.marketing.lead.aggregation;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationSourceService;
import com.huake.erp.marketing.lead.aggregation.constants.MarketingLeadAggregationApiConstants;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationEmbedJsReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationRegenerateTokenReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceBasicDetailReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceBasicSaveReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceBasicUpdateReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceDeleteReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceDetailReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourceNameCheckReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourcePageReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourcePlatformDetailReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationSourcePlatformSaveReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationWebhookUrlReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationEmbedJsRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourceBasicDetailRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourceDetailRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourcePageRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourcePlatformDetailRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationSourceSaveRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationWebhookUrlRespVo;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 线索聚合来源管理Controller
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@RestController
@RequestMapping(MarketingLeadAggregationApiConstants.BASE_PATH + "source")
@Api(tags = "线索聚合-来源管理")
public class MarketingLeadAggregationSourceController {

    @Resource
    private MarketingLeadAggregationSourceService sourceService;

    @ApiOperation("来源配置分页")
    @PostMapping("page")
    public BaseResult<Page<MarketingLeadAggregationSourcePageRespVo>> page(@RequestBody MarketingLeadAggregationSourcePageReqVo reqVo) {
        return sourceService.page(reqVo);
    }

    @ApiOperation("来源配置详情")
    @PostMapping("detail")
    public BaseResult<MarketingLeadAggregationSourceDetailRespVo> detail(@RequestBody MarketingLeadAggregationSourceDetailReqVo reqVo) {
        return sourceService.detail(reqVo);
    }

    @ApiOperation("来源基础配置详情")
    @PostMapping("basic/detail")
    public BaseResult<MarketingLeadAggregationSourceBasicDetailRespVo> basicDetail(@RequestBody MarketingLeadAggregationSourceBasicDetailReqVo reqVo) {
        return sourceService.basicDetail(reqVo);
    }

    @ApiOperation("校验来源名称")
    @PostMapping("basic/checkName")
    public BaseResult<Void> checkName(@RequestBody MarketingLeadAggregationSourceNameCheckReqVo reqVo) {
        return sourceService.checkSourceName(reqVo);
    }

    @ApiOperation("新增来源基础配置")
    @PostMapping("basic/save")
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> basicSave(@RequestBody MarketingLeadAggregationSourceBasicSaveReqVo reqVo) {
        return sourceService.saveBasicSource(reqVo);
    }

    @ApiOperation("编辑来源基础配置")
    @PostMapping("basic/update")
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> basicUpdate(@RequestBody MarketingLeadAggregationSourceBasicUpdateReqVo reqVo) {
        return sourceService.updateBasicSource(reqVo);
    }

    @ApiOperation("来源平台配置详情")
    @PostMapping("platform/detail")
    public BaseResult<MarketingLeadAggregationSourcePlatformDetailRespVo> platformDetail(@RequestBody MarketingLeadAggregationSourcePlatformDetailReqVo reqVo) {
        return sourceService.platformDetail(reqVo);
    }

    @ApiOperation("新增来源平台配置")
    @PostMapping("platform/save")
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> platformSave(@RequestBody MarketingLeadAggregationSourcePlatformSaveReqVo reqVo) {
        return sourceService.savePlatformSource(reqVo);
    }

    @ApiOperation("编辑来源平台配置")
    @PostMapping("platform/update")
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> platformUpdate(@RequestBody MarketingLeadAggregationSourcePlatformSaveReqVo reqVo) {
        return sourceService.updatePlatformSource(reqVo);
    }

    @ApiOperation("删除来源配置")
    @PostMapping("delete")
    public BaseResult<Boolean> delete(@RequestBody MarketingLeadAggregationSourceDeleteReqVo reqVo) {
        return sourceService.deleteSource(reqVo);
    }

    @ApiOperation("生成Webhook地址")
    @PostMapping("webhookUrl")
    public BaseResult<MarketingLeadAggregationWebhookUrlRespVo> webhookUrl(@RequestBody MarketingLeadAggregationWebhookUrlReqVo reqVo) {
        return sourceService.webhookUrl(reqVo);
    }

    @ApiOperation("生成官网嵌入JS内容")
    @PostMapping("embedJs")
    public BaseResult<MarketingLeadAggregationEmbedJsRespVo> embedJs(@RequestBody MarketingLeadAggregationEmbedJsReqVo reqVo) {
        return sourceService.embedJs(reqVo);
    }

    @ApiOperation("重新生成官网Token")
    @PostMapping("regenerateToken")
    public BaseResult<MarketingLeadAggregationSourceSaveRespVo> regenerateToken(@RequestBody MarketingLeadAggregationRegenerateTokenReqVo reqVo) {
        return sourceService.regenerateToken(reqVo);
    }
}
