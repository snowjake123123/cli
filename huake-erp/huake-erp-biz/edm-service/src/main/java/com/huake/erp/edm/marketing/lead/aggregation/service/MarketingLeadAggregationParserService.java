package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.lang.Validator;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.huake.erp.edm.marketing.lead.aggregation.service.parser.MarketingLeadAggregationPlatformParser;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 线索聚合平台解析服务
 *
 * @author 杨海生
 * @since 2026-06-16
 */
@Service
@Slf4j
public class MarketingLeadAggregationParserService {

    private final List<MarketingLeadAggregationPlatformParser> platformParsers;

    public MarketingLeadAggregationParserService(List<MarketingLeadAggregationPlatformParser> platformParsers) {
        this.platformParsers = platformParsers == null ? Collections.emptyList() : platformParsers;
    }

    public MarketingLeadAggregationStandardLeadDto parse(Integer sourcePlatform, Long sourceId, String rawPayload) {
        MarketingLeadAggregationPlatformParser platformParser = getPlatformParser(sourcePlatform);
        if (platformParser == null) {
            return buildEmptyStandardLead(sourcePlatform, sourceId);
        }
        MarketingLeadAggregationStandardLeadDto standardLeadDto = platformParser.parse(sourceId, sourcePlatform, rawPayload);
        if (Objects.nonNull(standardLeadDto)) {
            // 邮箱格式校验：上游平台(如百度营销)emailAccount 可能不是合法邮箱(如"网民邮箱账号")，统一丢弃
            if (StrUtil.isNotBlank(standardLeadDto.getEmail()) && !Validator.isEmail(standardLeadDto.getEmail())) {
                standardLeadDto.setEmail(null);
            }
            //todo 开发阶段使用log级别
            log.info("MarketingLeadAggregationStandardLeadDto:{}", standardLeadDto);
            return standardLeadDto;
        }
        return buildEmptyStandardLead(sourcePlatform, sourceId);
    }

    public String extractPlatformLeadId(MarketingLeadAggregationSource source, String rawPayload) {
        MarketingLeadAggregationPlatformParser platformParser = getPlatformParser(source.getSourcePlatform());
        if (platformParser == null) {
            return null;
        }
        return StrUtil.trim(platformParser.extractPlatformLeadId(source.getSourceId(), rawPayload));
    }

    public JSONObject parsePayload(String rawPayload) {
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

    private MarketingLeadAggregationPlatformParser getPlatformParser(Integer sourcePlatform) {
        if (sourcePlatform == null) {
            return null;
        }
        for (MarketingLeadAggregationPlatformParser platformParser : platformParsers) {
            if (platformParser.support(sourcePlatform)) {
                return platformParser;
            }
        }
        return null;
    }

    private MarketingLeadAggregationStandardLeadDto buildEmptyStandardLead(Integer sourcePlatform, Long sourceId) {
        MarketingLeadAggregationStandardLeadDto standardLeadDto = new MarketingLeadAggregationStandardLeadDto();
        standardLeadDto.setSourcePlatform(sourcePlatform);
        standardLeadDto.setSourceId(sourceId);
        standardLeadDto.setRawFieldMap(Collections.emptyMap());
        return standardLeadDto;
    }
}
