package com.huake.erp.edm.marketing.lead.aggregation.service.parser;

import cn.hutool.json.JSONObject;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationStandardLeadDto;
import com.huake.erp.marketing.lead.aggregation.dto.payload.FeiyuCrmLeadPayloadDto;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.model.base.enums.GenderTypeEnum;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 飞鱼CRM线索解析器
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Component
public class FeiyuCrmMarketingLeadAggregationPlatformParser extends AbstractMarketingLeadAggregationPlatformParser {

    private static final int MESSAGE_MAX_LENGTH = 300;
    private static final int CONTACT_REMARKS_MAX_LENGTH = 255;

    @Override
    public boolean support(Integer sourcePlatform) {
        return MarketingLeadAggregationSourcePlatformEnum.FEIYU_CRM.getCode().equals(sourcePlatform);
    }

    @Override
    public String extractPlatformLeadId(Long sourceId, String rawPayload) {
        // 飞鱼测试数据的枚举字段可能是中文，提取ID不能依赖整DTO转换。
        return trim(parsePayload(rawPayload).getStr("id"));
    }

    @Override
    public MarketingLeadAggregationStandardLeadDto parse(Long sourceId, Integer sourcePlatform, String rawPayload) {
        JSONObject payload = parsePayload(rawPayload);
        FeiyuCrmLeadPayloadDto payloadDto = toBean(payload, FeiyuCrmLeadPayloadDto.class);
        MarketingLeadAggregationStandardLeadDto standardLeadDto = initStandardLead(sourceId, sourcePlatform, payload);
        if (payloadDto == null) {
            return standardLeadDto;
        }
        standardLeadDto.setPlatformLeadId(trim(payloadDto.getId()));
        standardLeadDto.setLeadName(firstNonBlank(payloadDto.getName(), payloadDto.getAdvName()));
        // 飞鱼是B2C个人线索,客户名为线索本人姓名;adv_name为广告主(我方公司),不能作为客户名
        standardLeadDto.setCustomerName(trim(payloadDto.getName()));
        standardLeadDto.setContactName(trim(payloadDto.getName()));
        standardLeadDto.setPhone(trim(payloadDto.getTelphone()));
        standardLeadDto.setEmail(trim(payloadDto.getEmail()));
        standardLeadDto.setGender(resolveContactSex(payloadDto.getGender()));
        standardLeadDto.setWechat(trim(payloadDto.getWeixin()));
        standardLeadDto.setQq(trim(payloadDto.getQq()));
        String message = buildMessage(payloadDto);
        standardLeadDto.setMessage(message);
        standardLeadDto.setContactRemarks(limitLength(firstNonBlank(payloadDto.getRemark(), payloadDto.getFormRemark(), message),
                CONTACT_REMARKS_MAX_LENGTH));
        standardLeadDto.setProvinceName(trim(payloadDto.getProvinceName()));
        standardLeadDto.setCityName(trim(payloadDto.getCityName()));
        standardLeadDto.setCountyName(trim(payloadDto.getCountyName()));
        standardLeadDto.setDetailAddress(trim(payloadDto.getAddress()));
        return standardLeadDto;
    }

    private Integer resolveContactSex(String gender) {
        String trimGender = trim(gender);
        if (Objects.isNull(trimGender)) {
            return null;
        }
        if (Objects.equals(trimGender, "1") || Objects.equals(trimGender, "男") || Objects.equals(trimGender, "男性")) {
            return GenderTypeEnum.MAN.getVal();
        }
        if (Objects.equals(trimGender, "2") || Objects.equals(trimGender, "女") || Objects.equals(trimGender, "女性")) {
            return GenderTypeEnum.WOMAN.getVal();
        }
        if (Objects.equals(trimGender, "0") || Objects.equals(trimGender, "未知") || Objects.equals(trimGender, "保密")) {
            return GenderTypeEnum.UN_KNOW.getVal();
        }
        return null;
    }

    private String buildMessage(FeiyuCrmLeadPayloadDto payloadDto) {
        String remark = firstNonBlank(payloadDto.getRemark(), payloadDto.getFormRemark());
        if (Objects.nonNull(remark)) {
            return limitLength(remark, MESSAGE_MAX_LENGTH);
        }
        List<String> parts = new ArrayList<>();
        addLabelPart(parts, "广告计划", payloadDto.getAdName());
        addLabelPart(parts, "组件名称", payloadDto.getModuleName());
        addLabelPart(parts, "应用名称", payloadDto.getAppName());
        addLabelPart(parts, "转化状态", payloadDto.getClueConvertStatus());
        addLabelPart(parts, "渠道详情", payloadDto.getClueDataSourceDetail());
        if (parts.isEmpty()) {
            return null;
        }
        return limitLength(String.join("；", parts), MESSAGE_MAX_LENGTH);
    }

    private void addLabelPart(List<String> parts, String label, String value) {
        String trimValue = trim(value);
        if (Objects.isNull(trimValue) || trimValue.isBlank()) {
            return;
        }
        parts.add(label + "：" + trimValue);
    }

    private String limitLength(String value, int maxLength) {
        String trimValue = trim(value);
        if (Objects.isNull(trimValue) || trimValue.isBlank() || trimValue.length() <= maxLength) {
            return trimValue;
        }
        return trimValue.substring(0, maxLength);
    }
}
