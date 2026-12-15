package com.huake.erp.message.service;

import com.huake.erp.message.dao.MessageUserNotifySettingMapper;
import com.huake.erp.message.entity.MessageNotifyItem;
import com.huake.erp.message.enums.NotifyChannelEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotifyMuteServiceTest {

    private static final Long TENANT_ID = 10L;
    private static final String MSG_KEY = "CRM_CUSTOMER_HANDOVER_MSG";

    @Mock
    private NotifyItemCache notifyItemCache;
    @Mock
    private MessageUserNotifySettingMapper settingMapper;
    @InjectMocks
    private NotifyMuteService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void unmappedKeyIsNeverMuted() {
        when(notifyItemCache.getByMsgKey("CHAT_MSG")).thenReturn(null);

        assertTrue(service.mutedUsers(TENANT_ID, "CHAT_MSG", NotifyChannelEnum.POPUP, List.of(1L, 2L)).isEmpty());
        verifyNoInteractions(settingMapper);
    }

    @Test
    void requiredItemIsNeverMuted() {
        when(notifyItemCache.getByMsgKey("TENANT_EXPIRATION_REMINDER")).thenReturn(item("SYSTEM_03", true));

        assertTrue(service.mutedUsers(TENANT_ID, "TENANT_EXPIRATION_REMINDER", NotifyChannelEnum.POPUP, List.of(1L)).isEmpty());
        verifyNoInteractions(settingMapper);
    }

    @Test
    void onlyReceiversWhoTurnedItOffAreMuted() {
        // 一人关闭、一人开启：只有关闭的人被静音
        when(notifyItemCache.getByMsgKey(MSG_KEY)).thenReturn(item("CRM_02", false));
        when(settingMapper.selectMutedUserIds(TENANT_ID, "CRM_02", "POPUP", List.of(1L, 2L))).thenReturn(List.of(2L));

        assertEquals(Set.of(2L), service.mutedUsers(TENANT_ID, MSG_KEY, NotifyChannelEnum.POPUP, List.of(1L, 2L)));
    }

    @Test
    void nullAndDuplicateReceiversAreDroppedBeforeQuery() {
        when(notifyItemCache.getByMsgKey(MSG_KEY)).thenReturn(item("CRM_02", false));
        when(settingMapper.selectMutedUserIds(TENANT_ID, "CRM_02", "APP", List.of(1L, 3L))).thenReturn(List.of());

        assertTrue(service.mutedUsers(TENANT_ID, MSG_KEY, NotifyChannelEnum.APP, Arrays.asList(1L, null, 3L, 1L)).isEmpty());
        verify(settingMapper).selectMutedUserIds(TENANT_ID, "CRM_02", "APP", List.of(1L, 3L));
    }

    @Test
    void queryFailureFallsBackToNotMuted() {
        when(notifyItemCache.getByMsgKey(MSG_KEY)).thenReturn(item("CRM_02", false));
        when(settingMapper.selectMutedUserIds(TENANT_ID, "CRM_02", "POPUP", List.of(1L))).thenThrow(new IllegalStateException("db down"));

        assertTrue(service.mutedUsers(TENANT_ID, MSG_KEY, NotifyChannelEnum.POPUP, List.of(1L)).isEmpty());
    }

    @Test
    void missingTenantOrReceiversIsNotMuted() {
        assertTrue(service.mutedUsers(null, MSG_KEY, NotifyChannelEnum.POPUP, List.of(1L)).isEmpty());
        assertTrue(service.mutedUsers(TENANT_ID, MSG_KEY, NotifyChannelEnum.POPUP, List.of()).isEmpty());
        assertTrue(service.mutedUsers(TENANT_ID, MSG_KEY, NotifyChannelEnum.POPUP, Arrays.asList((Long) null)).isEmpty());
        assertTrue(service.mutedUsers(TENANT_ID, MSG_KEY, NotifyChannelEnum.POPUP, null).isEmpty());
        verifyNoInteractions(notifyItemCache, settingMapper);
    }

    private static MessageNotifyItem item(String code, boolean required) {
        MessageNotifyItem item = new MessageNotifyItem();
        item.setItemCode(code);
        item.setIsRequired(required);
        return item;
    }
}
