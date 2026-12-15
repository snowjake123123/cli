package com.huake.erp.mail.service.impl;

import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailSingleShowTask;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertSame;

class MailSendServiceImplTest {

    @Test
    void aggregateTimeKeepsOriginalSubmissionTime() {
        Date submissionTime = new Date(1_000L);
        MailInfo mail = new MailInfo();
        mail.setSendDate(submissionTime);
        MailSingleShowTask task = new MailSingleShowTask();
        task.setActualActivatedAt(new Date(2_000L));
        task.setCreateTime(new Date(500L));

        assertSame(submissionTime, MailSendServiceImpl.resolveMassSingleShowAggregateTime(mail, task));
    }

    @Test
    void aggregateTimeUsesActivationTimeOnlyForLegacyBlankValue() {
        Date activationTime = new Date(2_000L);
        MailInfo mail = new MailInfo();
        MailSingleShowTask task = new MailSingleShowTask();
        task.setActualActivatedAt(activationTime);
        task.setCreateTime(new Date(500L));

        assertSame(activationTime, MailSendServiceImpl.resolveMassSingleShowAggregateTime(mail, task));
    }

    @Test
    void aggregateTimeFallsBackToTaskCreationTime() {
        Date creationTime = new Date(500L);
        MailInfo mail = new MailInfo();
        MailSingleShowTask task = new MailSingleShowTask();
        task.setCreateTime(creationTime);

        assertSame(creationTime, MailSendServiceImpl.resolveMassSingleShowAggregateTime(mail, task));
    }
}
