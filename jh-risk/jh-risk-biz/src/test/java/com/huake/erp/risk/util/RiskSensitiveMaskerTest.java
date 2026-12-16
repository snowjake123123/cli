package com.huake.erp.risk.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 风控事件/通知敏感值清洗回归（GGXM-7458 D-13）。
 *
 * <p>覆盖“姓名混手机号”写入 risk_event.user_name 与“通知接收人”写入 notify_receivers 两条路径。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
class RiskSensitiveMaskerTest {

    /**
     * 姓名混手机号：姓名保留，手机号仅留末两位。
     */
    @Test
    void userNameWithMobileIsMasked() {
        assertEquals("张三 ***11", RiskSensitiveMasker.maskText("张三 13800001111"));
        assertFalse(RiskSensitiveMasker.maskText("张三 13800001111").contains("13800001111"));
    }

    /**
     * 姓名混邮箱：保留首字符与域名。
     */
    @Test
    void userNameWithEmailIsMasked() {
        assertEquals("张三 z***@example.com", RiskSensitiveMasker.maskText("张三 zhang@example.com"));
    }

    /**
     * 姓名混证件号：仅保留末四位。
     */
    @Test
    void userNameWithIdCardIsMasked() {
        assertEquals("张三 **** 123X", RiskSensitiveMasker.maskText("张三 11010119900101123X"));
    }

    /**
     * 座机同样清洗。
     */
    @Test
    void userNameWithLandlineIsMasked() {
        assertEquals("前台 ***66", RiskSensitiveMasker.maskText("前台 021-88886666"));
    }

    /**
     * 已脱敏姓名重复清洗保持幂等。
     */
    @Test
    void maskedUserNameIsIdempotent() {
        assertEquals("张三 ***11", RiskSensitiveMasker.maskText("张三 ***11"));
        assertEquals("张三 z***@example.com", RiskSensitiveMasker.maskText("张三 z***@example.com"));
        assertEquals("**** 123X", RiskSensitiveMasker.maskText("**** 123X"));
    }

    /**
     * 通知接收人：纯数字用户 ID 原样保留，混入的敏感值被清洗。
     */
    @Test
    void notifyReceiversKeepUserIdsAndMaskSensitiveTokens() {
        assertEquals("9001,9002", RiskSensitiveMasker.maskReceiverIds("9001,9002"));
        assertEquals("9001,张三 ***11", RiskSensitiveMasker.maskReceiverIds("9001,张三 13800001111"));
        assertEquals("9001,李四 l***@example.com",
                RiskSensitiveMasker.maskReceiverIds("9001,李四 lisi@example.com"));
    }

    /**
     * 空值与无敏感内容时不改变原文。
     */
    @Test
    void plainTextIsUnchanged() {
        assertEquals("张三", RiskSensitiveMasker.maskText("张三"));
        assertNull(RiskSensitiveMasker.maskText(null));
        assertEquals("", RiskSensitiveMasker.maskText(""));
    }
}
