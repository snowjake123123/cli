package com.huake.erp.mail.util;

import com.sun.mail.smtp.SMTPAddressFailedException;
import org.junit.jupiter.api.Test;

import javax.mail.MessagingException;
import javax.mail.internet.InternetAddress;
import java.net.ConnectException;
import java.net.SocketTimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MailSendUtilLowFailureTest {

    @Test
    void temporaryRecipientRejectionCanRetrySafely() throws Exception {
        SMTPAddressFailedException failure = new SMTPAddressFailedException(
                new InternetAddress("to@example.com"), "RCPT TO", 450, "mailbox busy");

        assertEquals(MailSendUtil.LowSendFailure.SAFE_RETRY,
                MailSendUtil.classifyLowSendFailure(failure));
    }

    @Test
    void permanentRecipientRejectionMustNotRetry() throws Exception {
        SMTPAddressFailedException failure = new SMTPAddressFailedException(
                new InternetAddress("missing@example.com"), "RCPT TO", 550, "no such user");

        assertEquals(MailSendUtil.LowSendFailure.PERMANENT,
                MailSendUtil.classifyLowSendFailure(failure));
    }

    @Test
    void nestedSmtpFailureIsClassifiedFromNextException() throws Exception {
        MessagingException wrapper = new MessagingException("send failed");
        wrapper.setNextException(new SMTPAddressFailedException(
                new InternetAddress("to@example.com"), "RCPT TO", 451, "try later"));

        assertEquals(MailSendUtil.LowSendFailure.SAFE_RETRY,
                MailSendUtil.classifyLowSendFailure(wrapper));
    }

    @Test
    void connectionRefusedIsSafeButSocketTimeoutIsUnknown() {
        MessagingException refused = new MessagingException("connect", new ConnectException("refused"));
        MessagingException timeout = new MessagingException("timeout", new SocketTimeoutException("read timed out"));

        assertEquals(MailSendUtil.LowSendFailure.SAFE_RETRY,
                MailSendUtil.classifyLowSendFailure(refused));
        assertEquals(MailSendUtil.LowSendFailure.UNKNOWN,
                MailSendUtil.classifyLowSendFailure(timeout));
    }
}
