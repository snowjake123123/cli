package com.huake.erp.mail.service;

import com.huake.erp.mail.entity.MailSingleShowTask;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MailSingleShowDispatchCoordinatorTest {

    @Test
    void normalDelayAlwaysStaysWithinTheTaskIntervalSnapshot() {
        MailSingleShowDispatchCoordinator coordinator = new MailSingleShowDispatchCoordinator();
        MailSingleShowTask task = new MailSingleShowTask();
        task.setMinIntervalSeconds(80);
        task.setMaxIntervalSeconds(360);

        for (int i = 0; i < 2_000; i++) {
            Integer delay = coordinator.normalDelay(task);
            assertTrue(delay != null && delay >= 80 && delay <= 360,
                    "delay must stay within the configured interval: " + delay);
        }
    }
}
