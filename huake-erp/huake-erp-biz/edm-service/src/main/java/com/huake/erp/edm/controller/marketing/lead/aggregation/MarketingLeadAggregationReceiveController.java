package com.huake.erp.edm.controller.marketing.lead.aggregation;

import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationReceiveService;
import com.huake.erp.marketing.lead.aggregation.constants.MarketingLeadAggregationApiConstants;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import cn.hutool.json.JSONUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 线索聚合外部接收Controller
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@RestController
@RequestMapping("/marketing/lead")
@Api(tags = "线索聚合-外部接收")
public class MarketingLeadAggregationReceiveController {

    @Resource
    private MarketingLeadAggregationReceiveService receiveService;

    @ApiOperation("飞鱼CRM Webhook推送入口")
    @IgnoreAuth
    @PostMapping("feiyu/{ruleCode}")
    public ResponseEntity<Map<String, Object>> feiyu(@PathVariable String ruleCode,
                                                     @RequestBody(required = false) Map<String, Object> reqBody,
                                                     HttpServletRequest request) {
        return receiveService.receive(MarketingLeadAggregationSourcePlatformEnum.FEIYU_CRM.getPlatformCode(), ruleCode, toRawBody(reqBody), request);
    }

    @ApiOperation("百度营销Webhook推送入口")
    @IgnoreAuth
    @PostMapping("baiduaff/{ruleCode}")
    public ResponseEntity<Map<String, Object>> baiduaff(@PathVariable String ruleCode,
                                                        @RequestBody(required = false) Map<String, Object> reqBody,
                                                        HttpServletRequest request) {
        return receiveService.receive(MarketingLeadAggregationSourcePlatformEnum.BAIDU_MARKETING.getPlatformCode(), ruleCode, toRawBody(reqBody), request);
    }

    @ApiOperation("腾讯广告Webhook推送入口")
    @IgnoreAuth
    @PostMapping("qq/{ruleCode}")
    public ResponseEntity<Map<String, Object>> qq(@PathVariable String ruleCode,
                                                  @RequestBody(required = false) Map<String, Object> reqBody,
                                                  HttpServletRequest request) {
        return receiveService.receive(MarketingLeadAggregationSourcePlatformEnum.TENCENT_ADS.getPlatformCode(), ruleCode, toRawBody(reqBody), request);
    }

    @ApiOperation("官网表单提交入口")
    @IgnoreAuth
    @PostMapping("website/{ruleCode}")
    public ResponseEntity<Map<String, Object>> website(@PathVariable String ruleCode,
                                                       @RequestBody(required = false) Map<String, Object> reqBody,
                                                       HttpServletRequest request) {
        return receiveService.receive(MarketingLeadAggregationSourcePlatformEnum.WEBSITE.getPlatformCode(), ruleCode, toRawBody(reqBody), request);
    }

    @ApiOperation("官网嵌入JS访问入口")
    @IgnoreAuth
    @GetMapping(value = "form/embed/{ruleCode}.js", produces = MarketingLeadAggregationApiConstants.CONTENT_TYPE_JAVASCRIPT)
    public ResponseEntity<String> embedFormJs(@PathVariable String ruleCode) {
        return receiveService.embedFormJs(ruleCode);
    }

    /**
     * 官网嵌入脚本不提供源码映射，匿名资源探测直接返回404，避免触发登录认证异常。
     *
     * @return 无响应体的404响应
     */
    @ApiOperation("官网嵌入JS源码映射探测入口")
    @IgnoreAuth
    @GetMapping("form/embed/{ruleCode}.js.map")
    public ResponseEntity<Void> embedFormSourceMap() {
        return ResponseEntity.notFound().build();
    }

    private String toRawBody(Map<String, Object> reqBody) {
        return reqBody == null ? null : JSONUtil.toJsonStr(reqBody);
    }
}
