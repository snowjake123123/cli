package com.huake.erp.mail.util;

import com.huake.erp.mail.entity.MailAddressVerifyRecord;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * MxSmtpEmailVerifier 单元测试（不依赖网络，仅覆盖纯逻辑分支）
 *
 * @author xiaokang
 * @since 2026-08-19
 */
class MxSmtpEmailVerifierTest {

    @Test
    void parseMxEntryShouldParsePriorityAndHost() {
        MxSmtpEmailVerifier.MxRecord record = MxSmtpEmailVerifier.parseMxEntry("10 mail.example.com.");
        assertNotNull(record);
        assertEquals(10, record.priority);
        assertEquals("mail.example.com", record.host);

        record = MxSmtpEmailVerifier.parseMxEntry("0 mx1.qq.com.");
        assertNotNull(record);
        assertEquals(0, record.priority);
        assertEquals("mx1.qq.com", record.host);
    }

    @Test
    void parseMxEntryShouldHandleNullHostAndBlank() {
        // 空主机（"."）由调用方过滤，这里只验证解析不抛异常
        assertNotNull(MxSmtpEmailVerifier.parseMxEntry("0 ."));
        assertNull(MxSmtpEmailVerifier.parseMxEntry("abc def"));
        assertNull(MxSmtpEmailVerifier.parseMxEntry(""));
    }

    @Test
    void applyProbeResultShouldMarkValidOn250() {
        MailAddressVerifyRecord record = new MailAddressVerifyRecord("a@example.com");
        MxSmtpEmailVerifier.applyProbeResult(record, 250, false);
        assertEquals(1, record.getIsValid());
    }

    @Test
    void applyProbeResultShouldMarkInvalidOn5xx() {
        MailAddressVerifyRecord record = new MailAddressVerifyRecord("a@example.com");
        MxSmtpEmailVerifier.applyProbeResult(record, 550, false);
        assertEquals(0, record.getIsValid());

        record = new MailAddressVerifyRecord("a@example.com");
        MxSmtpEmailVerifier.applyProbeResult(record, 551, false);
        assertEquals(0, record.getIsValid());
    }

    @Test
    void applyProbeResultShouldMarkUnknownOn4xxOrFailure() {
        MailAddressVerifyRecord record = new MailAddressVerifyRecord("a@example.com");
        MxSmtpEmailVerifier.applyProbeResult(record, 450, false);
        assertEquals(-1, record.getIsValid());

        record = new MailAddressVerifyRecord("a@example.com");
        MxSmtpEmailVerifier.applyProbeResult(record, null, false);
        assertEquals(-1, record.getIsValid());
    }

    @Test
    void applyProbeResultShouldMarkUnknownWhenCatchAllAccepts() {
        MailAddressVerifyRecord record = new MailAddressVerifyRecord("a@example.com");
        MxSmtpEmailVerifier.applyProbeResult(record, 250, true);
        assertEquals(-1, record.getIsValid());
    }

    @Test
    void applyProbeResultShouldMarkInvalidWhenCatchAllRejects() {
        // catch-all 域中仍被明确拒绝的地址，判定为无效
        MailAddressVerifyRecord record = new MailAddressVerifyRecord("a@example.com");
        MxSmtpEmailVerifier.applyProbeResult(record, 550, true);
        assertEquals(0, record.getIsValid());
    }
}
