package com.huake.erp.model.base.agent.desens;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 写回脱敏占位识别（GGXM-7458 DES-04）。
 *
 * <p>结构化掩码必须拒绝回填；城市级地址、乘号、规格符号与 Markdown 不得误拒。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
class AgentMaskPlaceholderTest {

    @Test
    void structuredMasksAreRejected() {
        assertTrue(AgentMaskPlaceholder.isMasked("***78", AgentSensitiveType.PHONE));
        assertTrue(AgentMaskPlaceholder.isMasked("j***@example.com", AgentSensitiveType.EMAIL));
        assertTrue(AgentMaskPlaceholder.isMasked("**** 1234", AgentSensitiveType.BANK_CARD));
        assertTrue(AgentMaskPlaceholder.isMasked("已隐藏", AgentSensitiveType.PAYMENT_INFO));
        assertTrue(AgentMaskPlaceholder.isMasked("已隐藏", AgentSensitiveType.BIRTH_DATE));
    }

    @Test
    void addressOnlyRejectsWholeHiddenPlaceholder() {
        assertTrue(AgentMaskPlaceholder.isMasked("已隐藏", AgentSensitiveType.ADDRESS));
        assertFalse(AgentMaskPlaceholder.isMasked("上海市", AgentSensitiveType.ADDRESS));
    }

    @Test
    void normalBusinessTextIsNotRejected() {
        assertFalse(AgentMaskPlaceholder.isMasked("**123**", AgentSensitiveType.PHONE));
        assertFalse(AgentMaskPlaceholder.isMasked("2*3*4", AgentSensitiveType.PHONE));
        assertFalse(AgentMaskPlaceholder.isMasked("规格 20*30cm", AgentSensitiveType.PHONE));
        assertFalse(AgentMaskPlaceholder.isStrongMaskedValue("**123**"));
        assertFalse(AgentMaskPlaceholder.isStrongMaskedValue("2*3*4"));
    }

    @Test
    void strongMaskDetectionCoversDynamicFields() {
        assertTrue(AgentMaskPlaceholder.isStrongMaskedValue("***78"));
        assertTrue(AgentMaskPlaceholder.isStrongMaskedValue("j***@example.com"));
        assertTrue(AgentMaskPlaceholder.isStrongMaskedValue("**** 1234"));
        assertTrue(AgentMaskPlaceholder.isStrongMaskedValue("已隐藏"));
    }

    /** D-07：掩码后的联系方式聚合串必须能识别为占位回填。 */
    @Test
    void maskedContactWaysAreRejected() {
        assertTrue(AgentMaskPlaceholder.isMasked("PHONE:***11; WECHAT:已隐藏",
                AgentSensitiveType.CONTACT_WAYS));
        assertTrue(AgentMaskPlaceholder.isMasked("微信:已隐藏; PHONE:***66",
                AgentSensitiveType.CONTACT_WAYS));
        assertTrue(AgentMaskPlaceholder.isStrongMaskedValue("PHONE:***11; WECHAT:已隐藏"));
        assertFalse(AgentMaskPlaceholder.isMasked("PHONE:13800001111; WECHAT:wx_zhangsan",
                AgentSensitiveType.CONTACT_WAYS));
    }

    /** 国际号码掩码（+49 *** 78）同样识别为占位，避免回填被当成真实号码。 */
    @Test
    void maskedInternationalPhoneIsRejected() {
        assertTrue(AgentMaskPlaceholder.isMasked("+49 *** 78", AgentSensitiveType.PHONE));
        assertTrue(AgentMaskPlaceholder.isStrongMaskedValue("+49 *** 78"));
        assertTrue(AgentMaskPlaceholder.isMasked("PHONE:+49 *** 78; WHATSAPP:+49 *** 78",
                AgentSensitiveType.CONTACT_WAYS));
    }
}
