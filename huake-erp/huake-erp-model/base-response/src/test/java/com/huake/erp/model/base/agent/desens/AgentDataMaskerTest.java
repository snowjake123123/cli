package com.huake.erp.model.base.agent.desens;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 统一脱敏规则（GGXM-7458 DES-01～DES-03）。
 *
 * <p>覆盖邮箱、电话、社交、金融、收付款、地址、证件、邮件正文引用/签名、显示名、附件名与官网参数清洗，
 * 并验证业务编号（HS 编码、型号、运单号、金额）不被误伤。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
class AgentDataMaskerTest {

    @Test
    void emailKeepsFirstCharacterAndDomain() {
        assertEquals("j***@example.com", AgentDataMasker.maskEmail("john.doe@example.com"));
        assertEquals("***@example.com", AgentDataMasker.maskEmail("a@example.com"));
        assertEquals(AgentDataMasker.HIDDEN, AgentDataMasker.maskEmail("not-an-email"));
    }

    @Test
    void phoneKeepsLastTwoDigitsOnly() {
        assertEquals("+49 *** 78", AgentDataMasker.maskPhone("+49 176 12345678"));
        assertEquals("电话：***11", AgentDataMasker.maskText("电话：13800001111"));
        assertEquals("联系 ***11", AgentDataMasker.maskText("联系 13800001111"));
        assertEquals("请拨打 +49 *** 78", AgentDataMasker.maskText("请拨打 +49 176 12345678"));
    }

    /**
     * 电话口径：保留可可靠识别的国家区号与末两位，区号未识别时只留末两位。
     */
    @Test
    void internationalPhoneKeepsReliableCountryCode() {
        assertEquals("+49 *** 78", AgentDataMasker.maskPhone("+49305550178"));
        assertEquals("+1 *** 71", AgentDataMasker.maskPhone("+14155552671"));
        assertEquals("+86 *** 11", AgentDataMasker.maskPhone("+8613800001111"));
        assertEquals("+44 *** 99", AgentDataMasker.maskPhone("+442079460099"));
        assertEquals("+81 *** 34", AgentDataMasker.maskPhone("+81312345634"));
        // 未知区号（+999 不在可靠区号集合内）不保留前缀
        assertEquals("***11", AgentDataMasker.maskPhone("+99912345611"));
        // 00 国际前缀写法与 + 写法一致
        assertEquals("+49 *** 78", AgentDataMasker.maskPhone("0049305550178"));
    }

    /**
     * 结构化电话、contactWays、备注/跟进与自由文本出口口径一致。
     */
    @Test
    void internationalPhoneAppliesToAllExits() {
        assertEquals("+49 *** 78", AgentSensitiveValue.clean("+49305550178", AgentSensitiveType.PHONE));
        assertEquals("客户备注 +49 *** 78",
                AgentSensitiveValue.clean("客户备注 +49305550178", AgentSensitiveType.TEXT));
        assertEquals("PHONE:+49 *** 78; WHATSAPP:+49 *** 78",
                AgentDataMasker.maskContactWays("PHONE:+49305550178; WHATSAPP:+49305550178"));
        assertEquals("请回拨 +1 *** 71",
                AgentDataMasker.maskText("请回拨 +1 415 555 2671"));
    }

    /**
     * 国际号码二次脱敏幂等，且 Markdown/乘号/规格不被误伤。
     */
    @Test
    void internationalPhoneMaskIsIdempotentAndSafe() {
        assertEquals("+49 *** 78", AgentDataMasker.maskPhone("+49 *** 78"));
        assertEquals("+49 *** 78", AgentDataMasker.maskText("+49 *** 78"));
        assertEquals("***78", AgentDataMasker.maskPhone("***78"));
        assertEquals("**123**", AgentDataMasker.maskText("**123**"));
        assertEquals("2*3*4", AgentDataMasker.maskText("2*3*4"));
        assertEquals("规格 20*30cm", AgentDataMasker.maskText("规格 20*30cm"));
    }

    /**
     * 业务编码：带业务标签的数字保持原样，带联系方式标签的数字仍脱敏。
     */
    @Test
    void businessCodeWithLabelIsKept() {
        String text = "海关编码8471300000 快递单号13800138000 产品编码13800138000 手机13800138000";
        assertEquals("海关编码8471300000 快递单号13800138000 产品编码13800138000 手机***00",
                AgentDataMasker.maskText(text));
    }

    /**
     * 业务编码标签清单：订单号、运单号、SKU、货号、批次号、物料/商品编码。
     */
    @Test
    void businessCodeLabelsAreProtected() {
        assertEquals("订单号：13800138000", AgentDataMasker.maskText("订单号：13800138000"));
        assertEquals("运单号 13800138000", AgentDataMasker.maskText("运单号 13800138000"));
        assertEquals("SKU=13800138000", AgentDataMasker.maskText("SKU=13800138000"));
        assertEquals("货号：13800138000", AgentDataMasker.maskText("货号：13800138000"));
        assertEquals("批次号：13800138000", AgentDataMasker.maskText("批次号：13800138000"));
        assertEquals("物料编码13800138000", AgentDataMasker.maskText("物料编码13800138000"));
        assertEquals("商品编码：13800138000", AgentDataMasker.maskText("商品编码：13800138000"));
        assertEquals("海关编码：8471300000", AgentDataMasker.maskText("海关编码：8471300000"));
    }

    /**
     * 联系方式标签与无标签号码仍按既有规则脱敏。
     */
    @Test
    void phoneLabelsStillMaskedWhileBusinessCodesKept() {
        assertEquals("手机***00", AgentDataMasker.maskText("手机13800138000"));
        assertEquals("电话：***00", AgentDataMasker.maskText("电话：13800138000"));
        assertEquals("联系电话 ***00", AgentDataMasker.maskText("联系电话 13800138000"));
        assertEquals("WhatsApp: ***00", AgentDataMasker.maskText("WhatsApp: 13800138000"));
        assertEquals("无标签 ***00", AgentDataMasker.maskText("无标签 13800138000"));
        // 国际区号口径不受业务标签保护影响
        assertEquals("电话 +49 *** 78", AgentDataMasker.maskText("电话 +49 30 5550178"));
        assertEquals("订单号 13800138000，手机 +49 *** 78",
                AgentDataMasker.maskText("订单号 13800138000，手机 +49 30 5550178"));
    }

    /**
     * 业务编码保护在备注/跟进（先脱敏再截断）链路上生效，且二次处理幂等、不误伤乘号文本。
     */
    @Test
    void businessCodeProtectionIsIdempotentAndAppliesToRemark() {
        String remark = "快递单号13800138000 产品编码13800138000 手机13800138000";
        String once = AgentSensitiveValue.clean(remark, AgentSensitiveType.TEXT);
        assertEquals("快递单号13800138000 产品编码13800138000 手机***00", once);
        assertEquals(once, AgentSensitiveValue.clean(once, AgentSensitiveType.TEXT));
        assertEquals("快递单号13800138000 产品编码13800138000 手机***00",
                AgentSensitiveValue.cleanText(remark));
        assertEquals("**123**", AgentDataMasker.maskText("**123**"));
        assertEquals("2*3*4", AgentDataMasker.maskText("2*3*4"));
        assertEquals("规格 20*30cm", AgentDataMasker.maskText("规格 20*30cm"));
    }

    @Test
    void socialAccountAndLinkAreHidden() {
        assertEquals(AgentDataMasker.HIDDEN, AgentDataMasker.mask("wx_abc123", AgentSensitiveType.SOCIAL));
        assertEquals("微信：已隐藏", AgentDataMasker.maskText("微信：wx_abc123"));
        assertEquals("Skype：已隐藏", AgentDataMasker.maskText("Skype：live:abc.def"));
        assertFalse(AgentDataMasker.maskText("主页 https://t.me/somebody").contains("somebody"));
    }

    @Test
    void bankAndPaymentInfoAreMasked() {
        assertEquals("**** 7890", AgentDataMasker.mask("6222 0212 3456 7890", AgentSensitiveType.BANK_CARD));
        assertEquals("银行账号：**** 7890", AgentDataMasker.maskText("银行账号：6222021234567890"));
        assertEquals("开户行：已隐藏", AgentDataMasker.maskText("开户行：中国银行上海分行"));
        assertEquals("SWIFT：已隐藏", AgentDataMasker.maskText("SWIFT：BKCHCNBJ"));
        assertEquals(AgentDataMasker.HIDDEN, AgentDataMasker.mask("中国银行上海分行", AgentSensitiveType.PAYMENT_INFO));
    }

    @Test
    void addressKeepsCityButHidesDetailAndPersonalAddress() {
        assertEquals("上海市", AgentDataMasker.maskAddress("上海市浦东新区世纪大道1号 5楼"));
        assertEquals("经营地址：上海市", AgentDataMasker.maskText("经营地址：上海市浦东新区世纪大道1号 5楼"));
        assertEquals("家庭住址：已隐藏", AgentDataMasker.maskText("家庭住址：上海市浦东新区世纪大道1号 5楼"));
        assertEquals(AgentDataMasker.HIDDEN, AgentDataMasker.maskAddress("某园区A栋"));
    }

    @Test
    void idCardIsMaskedButBusinessIdentifiersKept() {
        assertTrue(AgentDataMasker.maskText("身份证 11010119900101123X").endsWith("**** 123X"));
        String business = "HS 编码 8501.10.00，型号 AB-123，运单号 SF1234567890，订单号 123456789012345678，金额 1,234.56 USD";
        assertEquals(business, AgentDataMasker.maskText(business));
    }

    @Test
    void mailBodyHidesSignatureAndQuoteSegments() {
        String withSignature = "您好，报价见附件。\n请联系 jane@example.com 或 13800001111。\n\n-- \n张经理\n电话：13900002222";
        String masked = AgentDataMasker.maskMailBody(withSignature);
        assertFalse(masked.contains("13900002222"));
        assertFalse(masked.contains("jane@example.com"));
        assertTrue(masked.contains("j***@example.com"));
        assertTrue(masked.contains("***11"));
        assertTrue(masked.contains(AgentDataMasker.SIGNATURE_HIDDEN));

        String withQuote = "正文内容\n\n-----原始邮件-----\n发件人：sender@example.com\n电话：13800001111";
        String quoted = AgentDataMasker.maskMailBody(withQuote);
        assertFalse(quoted.contains("sender@example.com"));
        assertFalse(quoted.contains("13800001111"));
        assertTrue(quoted.contains(AgentDataMasker.QUOTE_HIDDEN));
    }

    @Test
    void maskBeforeTruncateDoesNotLeakSplitContactValue() {
        String body = "x".repeat(100) + " john.doe@example.com";
        String masked = AgentDataMasker.maskAndTruncateMailBody(body, 105);
        assertTrue(masked.length() <= 105);
        assertFalse(masked.contains("john.doe@example.com"));
    }

    @Test
    void displayNameAndFileNameMaskEmbeddedContactInfo() {
        assertEquals("张经理 ***11", AgentDataMasker.maskDisplayName("张经理 13800001111"));
        assertEquals("ACME ***@example.com", AgentDataMasker.maskDisplayName("ACME a@example.com"));
        assertEquals("报价-***11.pdf", AgentDataMasker.maskFileName("报价-13800001111.pdf"));
        assertEquals("合同2026-12-01.pdf", AgentDataMasker.maskFileName("合同2026-12-01.pdf"));
    }

    @Test
    void websiteKeepsPublicPartAndDropsSensitiveQuery() {
        assertEquals("https://example.com/about?id=3&utm_source=x",
                AgentDataMasker.sanitizeUrl("https://example.com/about?email=a@example.com&id=3&utm_source=x"));
        assertEquals("https://example.com/x",
                AgentDataMasker.sanitizeUrl("https://user:pass@example.com/x"));
    }

    @Test
    void contactWaysKeepsTypePrefixAndMasksValues() {
        String masked = AgentDataMasker.maskContactWays("PHONE:13800001111;WHATSAPP:13900002222");
        assertTrue(masked.startsWith("PHONE:***11;"));
        assertTrue(masked.endsWith("WHATSAPP:***22"));
    }

    /** D-01：社交账号在联系方式聚合串中必须整体隐藏。 */
    @Test
    void contactWaysHidesSocialAccounts() {
        assertEquals("PHONE:***11; WECHAT:已隐藏",
                AgentDataMasker.maskContactWays("PHONE:***11; WECHAT:wx_zhangsan"));
        assertEquals("WECHAT:已隐藏; SKYPE:已隐藏; QQ:已隐藏",
                AgentDataMasker.maskContactWays("WECHAT:wx_zhangsan;SKYPE:live:abc.def;QQ:12345678"));
        assertEquals("微信:已隐藏; PHONE:***66",
                AgentDataMasker.maskContactWays("微信:wx_zhangsan;PHONE:021-88886666"));
        assertEquals("contactPhone:***11; contactWechat:已隐藏",
                AgentDataMasker.maskContactWays("contactPhone:13800001111;contactWechat:wx_zhangsan"));
    }

    /** D-02：无标签银行卡号按银行语境或 Luhn 校验掩码，仅保留末四位。 */
    @Test
    void unlabeledBankCardIsMaskedByContextOrLuhn() {
        assertEquals("请把货款打到 **** 7890 招商银行",
                AgentDataMasker.maskText("请把货款打到 6222021234567890 招商银行"));
        assertEquals("请把货款打到 **** 7890 招商银行",
                AgentDataMasker.maskText("请把货款打到 6222 0212 3456 7890 招商银行"));
        assertEquals("**** 1111", AgentDataMasker.maskText("4111111111111111"));
    }

    /** D-03：街道在前、城市在后的地址只保留城市。 */
    @Test
    void reversedAddressKeepsCityOnly() {
        assertEquals("北京市", AgentDataMasker.maskAddress("朝阳区建国路88号 北京市"));
        assertEquals("地址：北京市", AgentDataMasker.maskText("地址：朝阳区建国路88号 北京市"));
    }

    /** D-05：无标签座机（区号-号码）必须脱敏。 */
    @Test
    void unlabeledLandlineIsMasked() {
        assertEquals("***66", AgentDataMasker.maskText("021-88886666"));
        assertEquals("前台 ***66", AgentDataMasker.maskText("前台 021-88886666"));
    }

    /** D-08：电话二次脱敏保持幂等。 */
    @Test
    void phoneMaskIsIdempotent() {
        assertEquals("***78", AgentDataMasker.maskPhone("***78"));
        assertEquals("***11", AgentDataMasker.maskPhone("***11"));
        assertEquals("PHONE:***11", AgentDataMasker.maskContactWays("PHONE:***11"));
        assertEquals("***78", AgentDataMasker.maskPhone("  ***78  "));
    }

    /** D-09：英文地址整段隐藏，邮编不残留。 */
    @Test
    void englishAddressAndPostalCodeAreHidden() {
        String masked = AgentDataMasker.maskText("Warehouse: 123 Main St, Springfield, IL 62704\nThanks");
        assertFalse(masked.contains("62704"));
        assertFalse(masked.contains("Main St"));
        assertTrue(masked.contains(AgentDataMasker.HIDDEN));
        assertEquals("邮编：已隐藏", AgentDataMasker.maskText("邮编：200120"));
    }

    /** D-04：备注/跟进内容必须先脱敏再截断，截断边界不得残留号码片段。 */
    @Test
    void remarkIsMaskedBeforeTruncate() {
        String remark = "y".repeat(495) + " 13800001111";
        String masked = AgentSensitiveValue.cleanText(remark);
        String truncated = masked.length() > 500 ? masked.substring(0, 500) : masked;
        assertFalse(truncated.contains("13800"));
        assertFalse(truncated.contains("13800001111"));
    }

    /** RQ-06：联系人/供货商等名称字段混入联系方式时需脱敏（DISPLAY_NAME 口径）。 */
    @Test
    void displayNameMasksEmbeddedContactInfo() {
        assertEquals("张经理 ***66", AgentDataMasker.maskDisplayName("张经理 021-88886666"));
        assertEquals("李四 ***11", AgentDataMasker.maskDisplayName("李四 13800001111"));
        assertEquals("王五 j***@example.com", AgentDataMasker.maskDisplayName("王五 j***@example.com"));
    }

    /** RQ-09：产品名称按自由文本清洗联系方式，同时保留型号中的普通数字。 */
    @Test
    void productNameMasksContactInfoButKeepsModelNumbers() {
        assertEquals("测试产品 ***11", AgentDataMasker.maskText("测试产品 13800001111"));
        assertEquals("型号 AB-1234567 规格 20*30cm", AgentDataMasker.maskText("型号 AB-1234567 规格 20*30cm"));
    }
}
