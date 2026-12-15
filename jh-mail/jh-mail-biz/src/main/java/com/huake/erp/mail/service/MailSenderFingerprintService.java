package com.huake.erp.mail.service;

import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.util.MassSingleShowHashUtil;
import com.huake.erp.mail.vo.account.MailAccountVo;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class MailSenderFingerprintService {
    public String fingerprint(MailAccountVo account) {
        return quotaSubjectKey(account);
    }

    public String quotaSubjectKey(MailAccountVo account) {
        return quotaSubjectKey(account.getAccountNo());
    }

    public String quotaSubjectKey(MailAccountInfo account) {
        return quotaSubjectKey(account.getAccountNo());
    }

    private String quotaSubjectKey(String accountNo) {
        return MassSingleShowHashUtil.sha256(lower(accountNo));
    }

    private String lower(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
