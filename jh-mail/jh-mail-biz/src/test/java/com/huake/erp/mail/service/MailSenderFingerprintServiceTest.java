package com.huake.erp.mail.service;

import com.huake.erp.mail.vo.account.MailAccountVo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class MailSenderFingerprintServiceTest {

    private final MailSenderFingerprintService service = new MailSenderFingerprintService();

    @Test
    void rebindingTheSameMailboxKeepsQuotaAndLaneIdentity() {
        MailAccountVo first = account(1L, " Sales@Example.com ", "smtp-a.example.com", 465);
        MailAccountVo rebound = account(2L, "sales@example.com", "smtp-b.example.com", 587);

        assertEquals(service.quotaSubjectKey(first), service.quotaSubjectKey(rebound));
        assertEquals(service.fingerprint(first), service.fingerprint(rebound));
    }

    @Test
    void differentMailboxesHaveDifferentIdentity() {
        assertNotEquals(service.quotaSubjectKey(account(1L, "a@example.com", "smtp.example.com", 465)),
                service.quotaSubjectKey(account(2L, "b@example.com", "smtp.example.com", 465)));
    }

    private MailAccountVo account(Long id, String accountNo, String smtpHost, Integer smtpPort) {
        MailAccountVo account = new MailAccountVo();
        account.setAccountId(id);
        account.setAccountNo(accountNo);
        account.setSmtpHost(smtpHost);
        account.setSmtpPort(smtpPort);
        return account;
    }
}
