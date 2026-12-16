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
        assertEquals("***78", AgentDataMasker.maskPhone("+49 176 12345678"));
        assertEquals("电话：***11", AgentDataMasker.maskText("电话：13800001111"));
        assertEquals("联系 ***11", AgentDataMasker.maskText("联系 13800001111"));
        assertEquals("请拨打 ***78", AgentDataMasker.maskText("请拨打 +49 176 12345678"));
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
}
