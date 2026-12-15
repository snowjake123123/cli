package com.huake.erp.edm.marketing.lead.aggregation.service.parser;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;
import com.huake.erp.marketing.lead.aggregation.dto.payload.TencentAdsLeadPayloadDto;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.model.base.enums.GenderTypeEnum;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 腾讯广告线索解析器
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Component
public class TencentAdsMarketingLeadAggregationPlatformParser extends AbstractMarketingLeadAggregationPlatformParser {

    private static final String BUNDLE_COMPANY_NAME = "公司名称";
    private static final String TEL_LOCATION_SEPARATOR = "-";
    private static final String EMPTY_QQ_PLACEHOLDER = "0";

    @Override
    public boolean support(Integer sourcePlatform) {
        return MarketingLeadAggregationSourcePlatformEnum.TENCENT_ADS.getCode().equals(sourcePlatform);
    }

    @Override
    public String extractPlatformLeadId(Long sourceId, String rawPayload) {
        TencentAdsLeadPayloadDto payloadDto = toBean(parsePayload(rawPayload), TencentAdsLeadPayloadDto.class);
        return payloadDto == null ? null : trim(payloadDto.getLeadsId());
    }

    @Override
    public MarketingLeadAggregationStandardLeadDto parse(Long sourceId, Integer sourcePlatform, String rawPayload) {
        JSONObject payload = parsePayload(rawPayload);
        TencentAdsLeadPayloadDto payloadDto = toBean(payload, TencentAdsLeadPayloadDto.class);
        MarketingLeadAggregationStandardLeadDto standardLeadDto = initStandardLead(sourceId, sourcePlatform, payload);
        if (payloadDto == null) {
            return standardLeadDto;
        }
        // 腾讯 bundle 为动态表单字段，公司名称优先作为客户名称。
        JSONObject bundle = resolveBundle(payloadDto.getBundle());
        String companyName = trim(bundle.getStr(BUNDLE_COMPANY_NAME));
        String leadName = firstNonBlank(companyName, payloadDto.getLeadsName());
        standardLeadDto.setPlatformLeadId(trim(payloadDto.getLeadsId()));
        standardLeadDto.setLeadName(leadName);
        standardLeadDto.setCustomerName(leadName);
        standardLeadDto.setContactName(trim(payloadDto.getLeadsName()));
        standardLeadDto.setPhone(trim(payloadDto.getLeadsTel()));
        standardLeadDto.setEmail(trim(payloadDto.getLeadsEmail()));
        standardLeadDto.setGender(resolveContactSex(payloadDto.getLeadsGender()));
        standardLeadDto.setWechat(trim(payloadDto.getLeadsWechat()));
        standardLeadDto.setQq(normalizeQq(payloadDto.getLeadsQq()));
        standardLeadDto.setDuty(trim(payloadDto.getProfession()));
        standardLeadDto.setCompanyName(companyName);
        standardLeadDto.setMessage(buildMessage(payloadDto, bundle));
        standardLeadDto.setCountryName(trim(payloadDto.getNationality()));
        fillTelLocation(standardLeadDto, payloadDto.getTelLocation());
        standardLeadDto.setDetailAddress(trim(payloadDto.getAddress()));
        return standardLeadDto;
    }

    /**
     * 腾讯广告未填写QQ时会回传字符串“0”，需要按空值处理，避免导入客户联系人后展示为QQ号。
     *
     * @param qq 腾讯广告原始QQ字段
     * @return 清洗后的QQ；未填写时返回空
     */
    private String normalizeQq(String qq) {
        String trimQq = trim(qq);
        return EMPTY_QQ_PLACEHOLDER.equals(trimQq) ? null : trimQq;
    }

    private JSONObject resolveBundle(String rawBundle) {
        String trimBundle = trim(rawBundle);
        if (StrUtil.isBlank(trimBundle) || !JSONUtil.isTypeJSON(trimBundle)) {
            return new JSONObject();
        }
        Object json = JSONUtil.parse(trimBundle);
        if (json instanceof JSONObject jsonObject) {
            return jsonObject;
        }
        return new JSONObject();
    }

    private Integer resolveContactSex(String gender) {
        String trimGender = trim(gender);
        if (Objects.isNull(trimGender)) {
            return null;
        }
        if (Objects.equals(trimGender, "GENDER_TYPE_MALE") || Objects.equals(trimGender, "男")
                || Objects.equals(trimGender, "男性")) {
            return GenderTypeEnum.MAN.getVal();
        }
        if (Objects.equals(trimGender, "GENDER_TYPE_FEMALE") || Objects.equals(trimGender, "女")
                || Objects.equals(trimGender, "女性")) {
            return GenderTypeEnum.WOMAN.getVal();
        }
        if (Objects.equals(trimGender, "GENDER_TYPE_UNKNOWN") || Objects.equals(trimGender, "未知")
                || Objects.equals(trimGender, "保密")) {
            return GenderTypeEnum.UN_KNOW.getVal();
        }
        return null;
    }

    private void fillTelLocation(MarketingLeadAggregationStandardLeadDto standardLeadDto, String telLocation) {
        String trimTelLocation = trim(telLocation);
        if (StrUtil.isBlank(trimTelLocation)) {
            return;
        }
        List<String> locations = StrUtil.splitTrim(trimTelLocation, TEL_LOCATION_SEPARATOR);
        if (locations.size() > 0) {
            standardLeadDto.setProvinceName(locations.get(0));
        }
        if (locations.size() > 1) {
            standardLeadDto.setCityName(locations.get(1));
        }
    }

    private String buildMessage(TencentAdsLeadPayloadDto payloadDto, JSONObject bundle) {
        String message = firstNonBlank(payloadDto.getCustomQa(), payloadDto.getAllFollowRecords());
        if (StrUtil.isNotBlank(message)) {
            return message;
        }
        List<String> parts = new ArrayList<>();
        addBundleParts(parts, bundle);
        addLabelPart(parts, "所在地", payloadDto.getLeadsArea());
        addLabelPart(parts, "电话归属地", payloadDto.getTelLocation());
        addLabelPart(parts, "页面名称", payloadDto.getPageName());
        addLabelPart(parts, "组件名称", payloadDto.getComponentName());
        addLabelPart(parts, "广告名称", payloadDto.getAdName());
        addLabelPart(parts, "广告组名称", payloadDto.getAdgroupName());
        addLabelPart(parts, "广告计划名称", payloadDto.getCampaignName());
        addLabelPart(parts, "素材名称", payloadDto.getCreativeName());
        addLabelPart(parts, "线索行为时间", payloadDto.getLeadsActionTime());
        addLabelPart(parts, "线索创建时间", payloadDto.getLeadsCreateTime());
        if (parts.isEmpty()) {
            return null;
        }
        return String.join("；", parts);
    }

    private void addBundleParts(List<String> parts, JSONObject bundle) {
        if (Objects.isNull(bundle) || bundle.isEmpty()) {
            return;
        }
        bundle.forEach((key, value) -> addLabelPart(parts, key, Objects.toString(value, null)));
    }

    private void addLabelPart(List<String> parts, String label, String value) {
        String trimValue = trim(value);
        if (StrUtil.isBlank(label) || StrUtil.isBlank(trimValue)) {
            return;
        }
        parts.add(label + "：" + trimValue);
    }
}
