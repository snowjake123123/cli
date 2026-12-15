package com.huake.erp.edm.marketing.lead.aggregation.service.parser;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;
import com.huake.erp.marketing.lead.aggregation.dto.payload.DouyinLaikeLeadPayloadDto;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.model.base.enums.GenderTypeEnum;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 抖音来客线索解析器
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Component
public class DouyinLaikeMarketingLeadAggregationPlatformParser extends AbstractMarketingLeadAggregationPlatformParser {

    private static final String DOUYIN_UNNAMED = "未命名";
    private static final String LEAD_NAME_PREFIX = "抖音来客线索";
    private static final String CUSTOMER_NAME_PREFIX = "抖音来客客户";
    private static final String CONTACT_NAME_PREFIX = "抖音来客用户";
    private static final int PHONE_TAIL_LENGTH = 4;
    private static final int CLUE_ID_TAIL_LENGTH = 6;
    private static final int MESSAGE_MAX_LENGTH = 1028;
    private static final int CONTACT_REMARKS_MAX_LENGTH = 255;

    @Override
    public boolean support(Integer sourcePlatform) {
        return MarketingLeadAggregationSourcePlatformEnum.DOUYIN_LAIKE.getCode().equals(sourcePlatform);
    }

    @Override
    public String extractPlatformLeadId(Long sourceId, String rawPayload) {
        DouyinLaikeLeadPayloadDto payloadDto = toBean(resolveOriginalPayload(parsePayload(rawPayload)), DouyinLaikeLeadPayloadDto.class);
        return payloadDto == null ? null : trim(payloadDto.getClueId());
    }

    @Override
    public MarketingLeadAggregationStandardLeadDto parse(Long sourceId, Integer sourcePlatform, String rawPayload) {
        JSONObject payload = parsePayload(rawPayload);
        JSONObject originalPayload = resolveOriginalPayload(payload);
        JSONObject decryptedPayload = resolveDecryptedPayload(payload);
        DouyinLaikeLeadPayloadDto payloadDto = toBean(originalPayload, DouyinLaikeLeadPayloadDto.class);
        MarketingLeadAggregationStandardLeadDto standardLeadDto = initStandardLead(sourceId, sourcePlatform, originalPayload);
        if (payloadDto == null) {
            return standardLeadDto;
        }
        String platformLeadId = trim(payloadDto.getClueId());
        String phone = trim(decryptedPayload.getStr("telephone"));
        String validName = resolveValidName(payloadDto.getName());
        String identitySuffix = resolveIdentitySuffix(phone, platformLeadId);
        String message = buildMessage(payloadDto);

        standardLeadDto.setPlatformLeadId(platformLeadId);
        standardLeadDto.setLeadName(resolveFallbackName(validName, LEAD_NAME_PREFIX, identitySuffix));
        standardLeadDto.setCustomerName(resolveFallbackName(validName, CUSTOMER_NAME_PREFIX, identitySuffix));
        standardLeadDto.setContactName(resolveFallbackName(validName, CONTACT_NAME_PREFIX, identitySuffix));
        standardLeadDto.setPhone(phone);
        standardLeadDto.setGender(resolveContactSex(payloadDto.getGender()));
        standardLeadDto.setWechat(trim(decryptedPayload.getStr("weixin")));
        standardLeadDto.setMessage(message);
        standardLeadDto.setContactRemarks(limitLength(firstNonBlank(payloadDto.getRemark(), payloadDto.getClueIntention(), message),
                CONTACT_REMARKS_MAX_LENGTH));
        // 抖音 country_name 实际是区县，不能写入国家字段。
        standardLeadDto.setCountryName(null);
        standardLeadDto.setProvinceName(firstNonBlank(payloadDto.getAutoProvinceName(), payloadDto.getProvinceName()));
        standardLeadDto.setCityName(firstNonBlank(payloadDto.getAutoCityName(), payloadDto.getCityName()));
        standardLeadDto.setCountyName(firstNonBlank(payloadDto.getCountyName(), payloadDto.getCountryName()));
        standardLeadDto.setDetailAddress(trim(payloadDto.getAddress()));
        return standardLeadDto;
    }

    private String resolveValidName(String name) {
        String trimName = trim(name);
        if (StrUtil.isBlank(trimName) || DOUYIN_UNNAMED.equals(trimName)) {
            return null;
        }
        return trimName;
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

    private String buildMessage(DouyinLaikeLeadPayloadDto payloadDto) {
        List<String> parts = new ArrayList<>();
        addRawPart(parts, firstNonBlank(payloadDto.getRemark(), payloadDto.getClueIntention()));
        addLabelPart(parts, "咨询产品", payloadDto.getProductName());
        addLabelPart(parts, "投放计划", payloadDto.getPromotionName());
        addLabelPart(parts, "手机号归属地", payloadDto.getTelAddr());
        addLabelPart(parts, "线索创建时间", payloadDto.getCreateTimeDetail());
        addLabelPart(parts, "抖音线索归属人", payloadDto.getClueOwnerName());
        addLabelPart(parts, "抖音员工昵称", payloadDto.getStaffNickname());
        if (parts.isEmpty()) {
            return null;
        }
        return limitLength(String.join("；", parts), MESSAGE_MAX_LENGTH);
    }

    private void addRawPart(List<String> parts, String value) {
        String trimValue = trim(value);
        if (StrUtil.isBlank(trimValue)) {
            return;
        }
        parts.add(trimValue);
    }

    private void addLabelPart(List<String> parts, String label, String value) {
        String trimValue = trim(value);
        if (StrUtil.isBlank(trimValue)) {
            return;
        }
        parts.add(label + "：" + trimValue);
    }

    private String limitLength(String value, int maxLength) {
        String trimValue = trim(value);
        if (StrUtil.isBlank(trimValue) || trimValue.length() <= maxLength) {
            return trimValue;
        }
        return trimValue.substring(0, maxLength);
    }

    private Integer resolveContactSex(Integer gender) {
        if (Objects.isNull(gender)) {
            return null;
        }
        if (Objects.equals(gender, 1)) {
            return GenderTypeEnum.MAN.getVal();
        }
        if (Objects.equals(gender, 2)) {
            return GenderTypeEnum.WOMAN.getVal();
        }
        if (Objects.equals(gender, 0)) {
            return GenderTypeEnum.UN_KNOW.getVal();
        }
        return null;
    }

    private JSONObject resolveOriginalPayload(JSONObject payload) {
        if (payload == null) {
            return new JSONObject();
        }
        JSONObject originalPayload = payload.getJSONObject("original");
        return originalPayload == null ? payload : originalPayload;
    }

    private JSONObject resolveDecryptedPayload(JSONObject payload) {
        if (payload == null) {
            return new JSONObject();
        }
        JSONObject decryptedPayload = payload.getJSONObject("decrypted");
        return decryptedPayload == null ? new JSONObject() : decryptedPayload;
    }
}
