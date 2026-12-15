package com.huake.erp.edm.controller.marketing.lead.aggregation;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationImportRecordService;
import com.huake.erp.marketing.lead.aggregation.constants.MarketingLeadAggregationApiConstants;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationImportRecordPageReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationImportRecordStatReqVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationImportRecordPageRespVo;
import com.huake.erp.marketing.lead.aggregation.vo.resp.MarketingLeadAggregationImportRecordStatRespVo;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 线索聚合导入记录Controller
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@RestController
@RequestMapping(MarketingLeadAggregationApiConstants.BASE_PATH + "importRecord")
@Api(tags = "线索聚合-导入记录")
public class MarketingLeadAggregationImportRecordController {

    @Resource
    private MarketingLeadAggregationImportRecordService importRecordService;

    @ApiOperation("导入记录列表")
    @PostMapping("/page")
    public BaseResult<Page<MarketingLeadAggregationImportRecordPageRespVo>> page(@RequestBody(required = false) MarketingLeadAggregationImportRecordPageReqVo reqVo) {
        return importRecordService.page(reqVo);
    }

    @ApiOperation("导入记录统计")
    @PostMapping("/stat")
    public BaseResult<MarketingLeadAggregationImportRecordStatRespVo> stat(@RequestBody(required = false) MarketingLeadAggregationImportRecordStatReqVo reqVo) {
        return importRecordService.stat(reqVo);
    }
}
