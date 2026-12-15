package com.huake.erp.edm.marketing.lead.aggregation.service.parser;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;
import com.huake.erp.marketing.lead.aggregation.dto.payload.BaiduMarketingLeadPayloadDto;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 百度营销线索解析器
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Component
public class BaiduMarketingLeadAggregationPlatformParser extends AbstractMarketingLeadAggregationPlatformParser {

    private static final String LEAD_NAME_PREFIX = "百度营销线索";
    private static final String CUSTOMER_NAME_PREFIX = "百度营销客户";
    private static final String CONTACT_NAME_PREFIX = "百度营销用户";
    private static final String IMAGE_MESSAGE_TEXT = "[图片]";
    private static final int PHONE_TAIL_LENGTH = 4;
    private static final int CLUE_ID_TAIL_LENGTH = 6;
    private static final int MESSAGE_MAX_LENGTH = 1028;
    private static final String MESSAGE_ITEM_SEPARATOR = "；";
    private static final String MESSAGE_KEY_VALUE_SEPARATOR = "：";

    @Override
    public boolean support(Integer sourcePlatform) {
        return MarketingLeadAggregationSourcePlatformEnum.BAIDU_MARKETING.getCode().equals(sourcePlatform);
    }

    @Override
    public String extractPlatformLeadId(Long sourceId, String rawPayload) {
        BaiduMarketingLeadPayloadDto payloadDto = toBean(parsePayload(rawPayload), BaiduMarketingLeadPayloadDto.class);
        return payloadDto == null ? null : trim(payloadDto.getClueId());
    }

    @Override
    public MarketingLeadAggregationStandardLeadDto parse(Long sourceId, Integer sourcePlatform, String rawPayload) {
        JSONObject payload = parsePayload(rawPayload);
        BaiduMarketingLeadPayloadDto payloadDto = toBean(payload, BaiduMarketingLeadPayloadDto.class);
        MarketingLeadAggregationStandardLeadDto standardLeadDto = initStandardLead(sourceId, sourcePlatform, payload);
        if (payloadDto == null) {
            return standardLeadDto;
        }
        String platformLeadId = trim(payloadDto.getClueId());
        String phone = trim(payloadDto.getCluePhoneNumber());
        String validName = trim(payloadDto.getUserName());
        String identitySuffix = resolveIdentitySuffix(phone, platformLeadId);

        standardLeadDto.setPlatformLeadId(platformLeadId);
        standardLeadDto.setLeadName(resolveFallbackName(validName, LEAD_NAME_PREFIX, identitySuffix));
        standardLeadDto.setCustomerName(resolveFallbackName(validName, CUSTOMER_NAME_PREFIX, identitySuffix));
        standardLeadDto.setContactName(resolveFallbackName(validName, CONTACT_NAME_PREFIX, identitySuffix));
        standardLeadDto.setPhone(phone);
        standardLeadDto.setEmail(trim(payloadDto.getEmailAccount()));
        standardLeadDto.setWechat(trim(payloadDto.getWechatAccount()));
        standardLeadDto.setMessage(resolveMessage(payloadDto, payload));
        standardLeadDto.setProvinceName(trim(payloadDto.getAreaProvince()));
        standardLeadDto.setCityName(trim(payloadDto.getArea()));
        return standardLeadDto;
    }

    private String resolveFallbackName(String validName, String prefix, String identitySuffix) {
        if (StrUtil.isNotBlank(validName)) {
            return validName;
        }
        if (StrUtil.isBlank(identitySuffix)) {
            return prefix;
        }
        return prefix + "-" + identitySuffix;
    }

    private String resolveIdentitySuffix(String phone, String platformLeadId) {
        String phoneTail = tail(phone, PHONE_TAIL_LENGTH);
        String clueIdTail = tail(platformLeadId, CLUE_ID_TAIL_LENGTH);
        if (StrUtil.isNotBlank(phoneTail) && StrUtil.isNotBlank(clueIdTail)) {
            return phoneTail + "-" + clueIdTail;
        }
        return firstNonBlank(phoneTail, clueIdTail);
    }

    private String tail(String value, int length) {
        String trimValue = trim(value);
        if (StrUtil.isBlank(trimValue)) {
            return null;
        }
        if (trimValue.length() <= length) {
            return trimValue;
        }
        return trimValue.substring(trimValue.length() - length);
    }

    private String resolveMessage(BaiduMarketingLeadPayloadDto payloadDto, JSONObject payload) {
        String rawFormDetail = resolveRawContent(payload, "formDetail", payloadDto.getFormDetail());
        String formDetail = formatContentArray(rawFormDetail, "name", "value");
        if (StrUtil.isNotBlank(formDetail)) {
            return formDetail;
        }
        String imMessage = formatImMessageArray(rawFormDetail);
        if (StrUtil.isNotBlank(imMessage)) {
            return imMessage;
        }
        if (StrUtil.isNotBlank(rawFormDetail)) {
            return null;
        }
        String rawAdditionalContent = resolveRawContent(payload, "additionalContent", payloadDto.getAdditionalContent());
        return formatContentArray(rawAdditionalContent, "contentKey", "contentValue");
    }

    private String resolveRawContent(JSONObject payload, String fieldName, String defaultValue) {
        if (Objects.isNull(payload)) {
            return trim(defaultValue);
        }
        Object value = payload.get(fieldName);
        if (Objects.isNull(value)) {
            return trim(defaultValue);
        }
        if (value instanceof JSONArray || value instanceof JSONObject) {
            return JSONUtil.toJsonStr(value);
        }
        return trim(String.valueOf(value));
    }

    /**
     * 将百度表单/附加内容数组转成可读文本，解析失败时回退原文。
     */
    private String formatContentArray(String rawContent, String keyField, String valueField) {
        String trimContent = trim(rawContent);
        if (StrUtil.isBlank(trimContent)) {
            return null;
        }
        if (!trimContent.startsWith("[") || !trimContent.endsWith("]")) {
            return limitLength(trimContent);
        }
        try {
            JSONArray contentArray = JSONUtil.parseArray(trimContent);
            List<String> parts = new ArrayList<>(contentArray.size());
            for (int i = 0; i < contentArray.size(); i++) {
                Object item = contentArray.get(i);
                if (!(item instanceof JSONObject itemObject)) {
                    continue;
                }
                String key = trim(itemObject.getStr(keyField));
                String value = trim(itemObject.getStr(valueField));
                if (StrUtil.isBlank(key) || StrUtil.isBlank(value)) {
                    continue;
                }
                parts.add(key + MESSAGE_KEY_VALUE_SEPARATOR + value);
            }
            if (parts.isEmpty()) {
                return null;
            }
            return limitLength(String.join(MESSAGE_ITEM_SEPARATOR, parts));
        } catch (Exception ex) {
            return limitLength(trimContent);
        }
    }

    /**
     * 百度爱番番 IM 会话数组转成可读文本。
     */
    private String formatImMessageArray(String rawContent) {
        String trimContent = trim(rawContent);
        if (StrUtil.isBlank(trimContent) || !trimContent.startsWith("[") || !trimContent.endsWith("]")) {
            return null;
        }
        try {
            JSONArray contentArray = JSONUtil.parseArray(trimContent);
            List<String> parts = new ArrayList<>(contentArray.size());
            for (int i = 0; i < contentArray.size(); i++) {
                Object item = contentArray.get(i);
                if (!(item instanceof JSONObject itemObject)) {
                    continue;
                }
                String content = formatImMessageContent(itemObject);
                if (StrUtil.isBlank(content)) {
                    continue;
                }
                parts.add(content);
            }
            if (parts.isEmpty()) {
                return null;
            }
            return limitLength(String.join(MESSAGE_ITEM_SEPARATOR, parts));
        } catch (Exception ex) {
            return null;
        }
    }

    private String formatImMessageContent(JSONObject itemObject) {
        String content = trim(itemObject.getStr("content"));
        if (StrUtil.isBlank(content)) {
            return null;
        }
        Integer contentType = itemObject.getInt("contentType");
        if (Objects.equals(contentType, 3) || isImageContent(content)) {
            return IMAGE_MESSAGE_TEXT;
        }
        return content;
    }

    private boolean isImageContent(String content) {
        String trimContent = trim(content);
        if (StrUtil.isBlank(trimContent) || !trimContent.startsWith("{") || !trimContent.endsWith("}")) {
            return false;
        }
        try {
            JSONObject contentObject = JSONUtil.parseObj(trimContent);
            return StrUtil.isNotBlank(contentObject.getStr("image_url"))
                    || StrUtil.isNotBlank(contentObject.getStr("thumb_url"));
        } catch (Exception ex) {
            return false;
        }
    }

    private String limitLength(String value) {
        String trimValue = trim(value);
        if (Objects.isNull(trimValue) || trimValue.length() <= MESSAGE_MAX_LENGTH) {
            return trimValue;
        }
        return trimValue.substring(0, MESSAGE_MAX_LENGTH);
    }
}
