package com.huake.erp.edm.marketing.lead.aggregation.service.parser;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.json.JSONObject;
import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationCustomFieldConfigService;
import com.huake.erp.edm.marketing.lead.aggregation.service.MarketingLeadAggregationSourceService;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;
import com.huake.erp.marketing.lead.aggregation.dto.payload.WebsiteLeadPayloadDto;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationCustomFieldConfig;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationFieldCodeEnum;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import org.apache.fory.util.StringUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 官网线索解析器
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Component
public class WebsiteMarketingLeadAggregationPlatformParser extends AbstractMarketingLeadAggregationPlatformParser {

    @Resource
    private MarketingLeadAggregationSourceService marketingLeadAggregationSourceService;
    @Resource
    private MarketingLeadAggregationCustomFieldConfigService marketingLeadAggregationCustomFieldConfigService;

    @Override
    public boolean support(Integer sourcePlatform) {
        return MarketingLeadAggregationSourcePlatformEnum.WEBSITE.getCode().equals(sourcePlatform);
    }

    @Override
    public String extractPlatformLeadId(Long sourceId, String rawPayload) {
        MarketingLeadAggregationSource marketingLeadAggregationSource = marketingLeadAggregationSourceService.getById(sourceId);
        if (Objects.nonNull(marketingLeadAggregationSource) && BooleanUtil.isTrue(marketingLeadAggregationSource.getIsCustomFieldConfig())) {
            List<MarketingLeadAggregationCustomFieldConfig> customFieldConfigs = marketingLeadAggregationCustomFieldConfigService.getBySourceId(sourceId);
            JSONObject payload = parsePayload(rawPayload);
            Map<String, String> mappingMap = customFieldConfigs.stream()
                    .collect(Collectors.toMap(MarketingLeadAggregationCustomFieldConfig::getFieldCode,
                            MarketingLeadAggregationCustomFieldConfig::getFieldName));
            String leadIdField = mappingMap.getOrDefault(MarketingLeadAggregationFieldCodeEnum.LEAD_ID.getCode(), MarketingLeadAggregationFieldCodeEnum.LEAD_ID.getCode());
            return payload.getStr(leadIdField);
        }
        WebsiteLeadPayloadDto payloadDto = toBean(parsePayload(rawPayload), WebsiteLeadPayloadDto.class);
        return payloadDto == null ? null : trim(payloadDto.getLeadId());
    }

    @Override
    public MarketingLeadAggregationStandardLeadDto parse(Long sourceId, Integer sourcePlatform, String rawPayload) {
        JSONObject payload = parsePayload(rawPayload);

        MarketingLeadAggregationSource marketingLeadAggregationSource = marketingLeadAggregationSourceService.getById(sourceId);
        MarketingLeadAggregationStandardLeadDto standardLeadDto = initStandardLead(sourceId, sourcePlatform, payload);
        WebsiteLeadPayloadDto payloadDto;
        if (Objects.nonNull(marketingLeadAggregationSource) && BooleanUtil.isTrue(marketingLeadAggregationSource.getIsCustomFieldConfig())) {
            List<MarketingLeadAggregationCustomFieldConfig> customFieldConfigs = marketingLeadAggregationCustomFieldConfigService.getBySourceId(sourceId);
            if (CollUtil.isEmpty(customFieldConfigs)) {
                return standardLeadDto;
            }

            Map<String, String> mappingMap = customFieldConfigs.stream()
                    .collect(Collectors.toMap(MarketingLeadAggregationCustomFieldConfig::getFieldCode,
                            MarketingLeadAggregationCustomFieldConfig::getFieldName));
            // 设置自定义字段数据
            applyCustomFieldConfig(standardLeadDto, mappingMap, payload);
            return standardLeadDto;
        } else {
            payloadDto = toBean(payload, WebsiteLeadPayloadDto.class);
        }

        if (payloadDto == null) {
            return standardLeadDto;
        }
        standardLeadDto.setPlatformLeadId(trim(payloadDto.getLeadId()));
        standardLeadDto.setLeadName(firstNonBlank(payloadDto.getName(), payloadDto.getCompany()));
        standardLeadDto.setCustomerName(firstNonBlank(payloadDto.getCompany(), payloadDto.getName()));
        standardLeadDto.setContactName(trim(payloadDto.getName()));
        standardLeadDto.setPhone(trim(payloadDto.getPhone()));
        standardLeadDto.setEmail(trim(payloadDto.getEmail()));
        standardLeadDto.setCompanyName(trim(payloadDto.getCompany()));
        standardLeadDto.setMessage(trim(payloadDto.getMessage()));
        return standardLeadDto;
    }

    /**
     * 应用自定义字段配置
     *
     * @param dto        标准线索DTO
     * @param mappingMap 自定义字段映射关系
     * @param payload    原始Payload
     */
    private void applyCustomFieldConfig(MarketingLeadAggregationStandardLeadDto dto,
                                        Map<String, String> mappingMap,
                                        JSONObject payload) {
        setFieldIfPresent(MarketingLeadAggregationFieldCodeEnum.PHONE, mappingMap, payload, dto::setPhone);
        setFieldIfPresent(MarketingLeadAggregationFieldCodeEnum.EMAIL, mappingMap, payload, dto::setEmail);
        setFieldIfPresent(MarketingLeadAggregationFieldCodeEnum.MESSAGE, mappingMap, payload, dto::setMessage);
        setFieldIfPresent(MarketingLeadAggregationFieldCodeEnum.NAME, mappingMap, payload, dto::setContactName);
        setFieldIfPresent(MarketingLeadAggregationFieldCodeEnum.COMPANY, mappingMap, payload, dto::setCompanyName);
        setFieldIfPresent(MarketingLeadAggregationFieldCodeEnum.LEAD_ID, mappingMap, payload, dto::setPlatformLeadId);
    }

    /**
     * 设置字段数据
     *
     * @param fieldCodeEnum 字段枚举
     * @param mappingMap    自定义字段映射关系
     * @param payload       原始Payload
     * @param setter        设置器
     */
    private void setFieldIfPresent(MarketingLeadAggregationFieldCodeEnum fieldCodeEnum,
                                   Map<String, String> mappingMap,
                                   JSONObject payload,
                                   Consumer<String> setter) {
        String customFieldName = mappingMap.getOrDefault(fieldCodeEnum.getCode(), fieldCodeEnum.getCode());
        if (StringUtils.isNotBlank(customFieldName) && payload.containsKey(customFieldName)) {
            setter.accept(payload.getStr(customFieldName));
        }
    }
}
