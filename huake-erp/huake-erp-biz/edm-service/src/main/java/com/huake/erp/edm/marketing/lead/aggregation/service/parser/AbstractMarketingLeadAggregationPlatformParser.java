package com.huake.erp.edm.marketing.lead.aggregation.service.parser;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 线索聚合平台解析器抽象基类
 *
 * @author 杨海生
 * @since 2026-06-17
 */
public abstract class AbstractMarketingLeadAggregationPlatformParser implements MarketingLeadAggregationPlatformParser {

    protected JSONObject parsePayload(String rawPayload) {
        String trimPayload = StrUtil.trim(rawPayload);
        if (StrUtil.isBlank(trimPayload) || !JSONUtil.isTypeJSON(trimPayload)) {
            return new JSONObject();
        }
        Object json = JSONUtil.parse(trimPayload);
        if (json instanceof JSONObject jsonObject) {
            return jsonObject;
        }
        return new JSONObject();
    }

    protected <T> T toBean(JSONObject payload, Class<T> beanClass) {
        if (Objects.isNull(payload) || beanClass == null) {
            return null;
        }
        return JSONUtil.toBean(payload, beanClass, false);
    }

    protected String trim(String value) {
        return StrUtil.trim(value);
    }

    protected String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            String trimValue = StrUtil.trim(value);
            if (StrUtil.isNotBlank(trimValue)) {
                return trimValue;
            }
        }
        return null;
    }

    protected Map<String, Object> toMap(JSONObject payload) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (Objects.isNull(payload)) {
            return result;
        }
        payload.forEach(result::put);
        return result;
    }

    protected MarketingLeadAggregationStandardLeadDto initStandardLead(Long sourceId,
                                                                       Integer sourcePlatform,
                                                                       JSONObject payload) {
        MarketingLeadAggregationStandardLeadDto standardLeadDto = new MarketingLeadAggregationStandardLeadDto();
        standardLeadDto.setSourceId(sourceId);
        standardLeadDto.setSourcePlatform(sourcePlatform);
        standardLeadDto.setRawFieldMap(toMap(payload));
        return standardLeadDto;
    }
}
