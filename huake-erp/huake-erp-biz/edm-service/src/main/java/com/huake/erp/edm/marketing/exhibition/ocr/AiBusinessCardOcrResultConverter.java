package com.huake.erp.edm.marketing.exhibition.ocr;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrContactResult;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRawResult;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.edm.enums.MarketingExhibitionCardOcrStatusEnum;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 大模型名片 OCR 结构化 JSON 转业务统一结果。
 *
 * @author Codex
 * @since 2026-07-08
 */
final class AiBusinessCardOcrResultConverter {

    private AiBusinessCardOcrResultConverter() {
    }

    static BusinessCardOcrRawResult convert(String structuredJson, String fallbackProvider) {
        JSONObject json = parseJson(structuredJson);
        BusinessCardOcrRawResult result = new BusinessCardOcrRawResult();
        result.setProvider(clean(firstNotBlank(json.getString("provider"), fallbackProvider)));
        result.setOcrStatus(clean(json.getString("ocrStatus")));
        if (CharSequenceUtil.isBlank(result.getOcrStatus())) {
            result.setOcrStatus(MarketingExhibitionCardOcrStatusEnum.RECOGNIZED.name());
        }
        result.setConfidence(parseConfidence(json.get("confidence")));
        result.setRawText(clean(json.getString("rawText")));
        result.setRawJson(clean(firstNotBlank(json.getString("rawJson"), structuredJson)));
        result.setCompanyName(clean(json.getString("companyName")));
        result.setCompanyWebsite(clean(json.getString("companyWebsite")));
        result.setCompanyAddress(clean(json.getString("companyAddress")));
        result.setContacts(parseContacts(json.getJSONArray("contacts")));
        validateResult(result);
        return result;
    }

    private static JSONObject parseJson(String structuredJson) {
        if (CharSequenceUtil.isBlank(structuredJson)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_RESULT_EMPTY);
        }
        try {
            return JSON.parseObject(structuredJson);
        } catch (Exception e) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_SERVICE_ERROR);
        }
    }

    private static List<BusinessCardOcrContactResult> parseContacts(JSONArray contactsJson) {
        if (CollUtil.isEmpty(contactsJson)) {
            return List.of();
        }
        List<BusinessCardOcrContactResult> contacts = new ArrayList<>();
        for (Object item : contactsJson) {
            if (!(item instanceof JSONObject json)) {
                continue;
            }
            BusinessCardOcrContactResult contact = new BusinessCardOcrContactResult();
            contact.setName(clean(json.getString("name")));
            contact.setPosition(clean(json.getString("position")));
            contact.setMobile(clean(json.getString("mobile")));
            contact.setTelephone(clean(json.getString("telephone")));
            contact.setEmail(clean(json.getString("email")));
            contact.setConfidence(parseConfidence(json.get("confidence")));
            if (!isEmptyContact(contact)) {
                contacts.add(contact);
            }
        }
        return contacts;
    }

    private static void validateResult(BusinessCardOcrRawResult result) {
        if (MarketingExhibitionCardOcrStatusEnum.RECOGNIZE_FAILED.name().equals(result.getOcrStatus())
                || isEmptyResult(result)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_RESULT_EMPTY);
        }
    }

    private static boolean isEmptyResult(BusinessCardOcrRawResult result) {
        return CharSequenceUtil.isBlank(result.getCompanyName())
                && CharSequenceUtil.isBlank(result.getCompanyWebsite())
                && CharSequenceUtil.isBlank(result.getCompanyAddress())
                && CollUtil.isEmpty(result.getContacts());
    }

    private static boolean isEmptyContact(BusinessCardOcrContactResult contact) {
        return CharSequenceUtil.isBlank(contact.getName())
                && CharSequenceUtil.isBlank(contact.getPosition())
                && CharSequenceUtil.isBlank(contact.getMobile())
                && CharSequenceUtil.isBlank(contact.getTelephone())
                && CharSequenceUtil.isBlank(contact.getEmail());
    }

    private static BigDecimal parseConfidence(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        String text = clean(String.valueOf(value));
        if (text == null) {
            return null;
        }
        try {
            if (text.endsWith("%")) {
                return new BigDecimal(text.substring(0, text.length() - 1).trim())
                        .divide(BigDecimal.valueOf(100));
            }
            return new BigDecimal(text);
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    private static String clean(String value) {
        if (CharSequenceUtil.isBlank(value) || "null".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return value.trim();
    }

    private static String firstNotBlank(String first, String second) {
        return CharSequenceUtil.isNotBlank(first) ? first : second;
    }
}
