package com.huake.erp.message.service;

import com.huake.erp.message.vo.PopupMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageInfoServiceSilentTest {

    @Test
    void silentCopyKeepsContentAndLeavesOriginalUntouched() {
        PopupMessage message = new PopupMessage();
        message.setMessageId(1L);
        message.setMsgKey("NEW_MAIL_MSG");
        message.setMsgTitle("新邮件");
        message.setToIds(List.of(1L, 2L));

        PopupMessage silent = MessageInfoService.toSilent(message);

        assertTrue(silent.getSilent());
        assertEquals(1L, silent.getMessageId());
        assertEquals("NEW_MAIL_MSG", silent.getMsgKey());
        assertEquals("新邮件", silent.getMsgTitle());
        assertNull(message.getSilent());
    }
}
