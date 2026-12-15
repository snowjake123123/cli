package com.huake.erp.edm.controller.marketing.lead.aggregation;

import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationReceiveLeadService;
import com.huake.erp.marketing.lead.aggregation.constants.MarketingLeadAggregationApiConstants;
import com.huake.erp.marketing.lead.aggregation.vo.req.MarketingLeadAggregationReceiveLeadRawPayloadReqVo;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 线索聚合接收原始数据Controller
 *
 * @author 杨海生
 * @since 2026-07-05
 */
@RestController
@RequestMapping(MarketingLeadAggregationApiConstants.BASE_PATH + "receiveLead")
@Api(tags = "线索聚合-接收原始数据")
public class MarketingLeadAggregationReceiveLeadController {

    @Resource
    private MarketingLeadAggregationReceiveLeadService receiveLeadService;

    @ApiOperation("查询原始数据")
    @PostMapping("rawPayload")
    public BaseResult<Object> rawPayload(@RequestBody(required = false) MarketingLeadAggregationReceiveLeadRawPayloadReqVo reqVo) {
        return receiveLeadService.rawPayload(reqVo);
    }
}
