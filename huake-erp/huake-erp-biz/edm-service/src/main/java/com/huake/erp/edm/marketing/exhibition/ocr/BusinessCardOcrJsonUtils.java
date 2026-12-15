package com.huake.erp.edm.marketing.exhibition.ocr;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 名片 OCR 识别 JSON 工具类
 *
 * @author xiaokang
 * @since 2026-07-08
 */
final class BusinessCardOcrJsonUtils {

    private BusinessCardOcrJsonUtils() {
    }

    static String buildPrompt() {
        return """
                你是名片 OCR 识别助手。请识别图片中的名片内容，并只返回一个合法 JSON 对象，不要 Markdown，不要解释。
                
                JSON 字段必须为：
                {
                  "companyName": "公司全称，未识别填空字符",
                  "companyWebsite": "官网或网址，未识别填空字符",
                  "companyAddress": "详细地址，未识别填空字符",
                  "rawText": "按行拼接的原始 OCR 文本，未识别填空字符",
                  "confidence": "0 到 1 的整体置信度数字，无法判断填空字符",
                  "contacts": [
                    {
                      "name": "联系人姓名，未识别填空字符",
                      "position": "职位/职务，未识别填空字符",
                      "department": "部门，未识别填空字符",
                      "mobile": "手机号，未识别填空字符,去除空格和非数字字符，仅保留数字",
                      "telephone": "固定电话/座机，未识别填空字符,去除空格",
                      "email": "邮箱，未识别填空字符",
                      "confidence": "0 到 1 的联系人置信度数字，无法判断填空字符"
                    }
                  ]
                }
                
                规则：
                1. 不要臆造图片中没有的信息。
                2. 字段必须齐全，未识别到的字段填空字符，contacts 未识别到联系人时返回空数组。
                3. 电话号码保留国家区号、区号、分机、短横线、空格等关键符号。
                4. 如果同一张名片存在多个联系人，contacts 返回多个对象。
                5. rawText 尽量保留 OCR 原始行顺序，用 \\n 拼接。
                6. 不要输出 JSON 以外的任何内容。
                """;
    }

    static String toStructuredJson(String modelContent, String provider, String model) {
        return JSON.toJSONString(parseModelJson(modelContent, provider, model));
    }

    static JSONObject extractJsonObject(String content) {
        if (content == null) {
            throw new IllegalArgumentException("OCR 返回内容为空");
        }
        String text = content.trim();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:json)?\\s*", "");
            text = text.replaceFirst("\\s*```$", "");
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("OCR 返回内容不是 JSON 对象：" + content);
        }
        return JSON.parseObject(text.substring(start, end + 1));
    }

    private static BusinessCardResult parseModelJson(String content, String provider, String model) {
        JSONObject json = extractJsonObject(content);
        BusinessCardResult result = new BusinessCardResult();
        result.provider = provider;
        result.model = model;
        result.ocrStatus = "RECOGNIZED";
        result.rawJson = json.toJSONString();
        result.companyName = clean(json.getString("companyName"));
        result.companyWebsite = clean(json.getString("companyWebsite"));
        result.companyAddress = clean(json.getString("companyAddress"));
        result.rawText = clean(json.getString("rawText"));
        result.confidence = parseConfidence(json.get("confidence"));
        result.contacts = parseContacts(json.getJSONArray("contacts"));

        if (isEmpty(result)) {
            result.ocrStatus = "RECOGNIZE_FAILED";
        } else if (result.contacts.isEmpty() || result.contacts.stream().anyMatch(BusinessCardOcrJsonUtils::isPartialContact)) {
            result.ocrStatus = "PARTIAL_RECOGNIZED";
        }
        return result;
    }

    private static List<ContactResult> parseContacts(JSONArray contactsJson) {
        if (contactsJson == null || contactsJson.isEmpty()) {
            return List.of();
        }
        List<ContactResult> contacts = new ArrayList<>();
        for (Object item : contactsJson) {
            if (!(item instanceof JSONObject json)) {
                continue;
            }
            ContactResult contact = new ContactResult();
            contact.name = clean(json.getString("name"));
            contact.position = clean(json.getString("position"));
            contact.department = clean(json.getString("department"));
            contact.mobile = clean(json.getString("mobile"));
            contact.telephone = clean(json.getString("telephone"));
            contact.email = clean(json.getString("email"));
            contact.confidence = parseConfidence(json.get("confidence"));
            if (!isEmptyContact(contact)) {
                contacts.add(contact);
            }
        }
        return contacts;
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
        if (isBlank(value) || "null".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return value.trim();
    }

    static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    static boolean isNotBlank(String value) {
        return !isBlank(value);
    }

    private static boolean isEmpty(BusinessCardResult result) {
        return isBlank(result.companyName)
                && isBlank(result.companyWebsite)
                && isBlank(result.companyAddress)
                && (result.contacts == null || result.contacts.isEmpty());
    }

    private static boolean isPartialContact(ContactResult contact) {
        return isBlank(contact.name) || (isBlank(contact.mobile) && isBlank(contact.telephone));
    }

    private static boolean isEmptyContact(ContactResult contact) {
        return isBlank(contact.name)
                && isBlank(contact.position)
                && isBlank(contact.department)
                && isBlank(contact.mobile)
                && isBlank(contact.telephone)
                && isBlank(contact.email);
    }


    @Getter
    @Setter
    public static class BusinessCardResult {
        private String provider;
        private String model;
        private String ocrStatus;
        private BigDecimal confidence;
        private String rawText;
        private String rawJson;
        private String companyName;
        private String companyWebsite;
        private String companyAddress;
        private List<ContactResult> contacts = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class ContactResult {
        private String name;
        private String position;
        private String department;
        private String mobile;
        private String telephone;
        private String email;
        private BigDecimal confidence;
    }
}
