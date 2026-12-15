package com.huake.erp.message.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.message.dao.MessageUserNotifySettingMapper;
import com.huake.erp.message.dao.MessageUserPreferenceMapper;
import com.huake.erp.message.entity.MessageNotifyItem;
import com.huake.erp.message.entity.MessageUserNotifySetting;
import com.huake.erp.message.entity.MessageUserPreference;
import com.huake.erp.message.vo.NotifyItemVo;
import com.huake.erp.message.vo.NotifySettingVo;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MessageNotifySettingServiceTest {

    private static final Long TENANT_ID = 10L;

    @Mock
    private NotifyItemCache notifyItemCache;
    @Mock
    private MessageUserNotifySettingMapper settingMapper;
    @Mock
    private MessageUserPreferenceMapper preferenceMapper;
    @InjectMocks
    private MessageNotifySettingService service;

    private SecurityUserInfo user;

    @BeforeEach
    void setUp() {
        for (Class<?> clazz : List.of(MessageUserNotifySetting.class, MessageUserPreference.class)) {
            if (TableInfoHelper.getTableInfo(clazz) == null) {
                TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), clazz);
            }
        }
        MockitoAnnotations.openMocks(this);
        user = new SecurityUserInfo();
        user.setTenantId(TENANT_ID);
        user.setOrgId(30L);
        user.setUserId(20L);
    }

    @Test
    void disablingRequiredItemIsRejected() {
        when(notifyItemCache.getByCode("SYSTEM_01")).thenReturn(item("SYSTEM", "SYSTEM_01", true));

        assertThrows(ServiceException.class, () -> service.updateItem(user, "SYSTEM_01", false));
        verify(settingMapper, never()).insert(any(MessageUserNotifySetting.class));
    }

    @Test
    void unknownItemIsRejected() {
        when(notifyItemCache.getByCode("NOPE")).thenReturn(null);

        assertThrows(ServiceException.class, () -> service.updateItem(user, "NOPE", false));
    }

    @Test
    void disablingWritesPopupAndAppRows() {
        when(notifyItemCache.getByCode("FMS_04")).thenReturn(item("FMS", "FMS_04", false));

        service.updateItem(user, "FMS_04", false);

        ArgumentCaptor<MessageUserNotifySetting> captor = ArgumentCaptor.forClass(MessageUserNotifySetting.class);
        verify(settingMapper, times(2)).insert(captor.capture());
        assertEquals(List.of("POPUP", "APP"), captor.getAllValues().stream().map(MessageUserNotifySetting::getChannel).toList());
        assertTrue(captor.getAllValues().stream().allMatch(s -> !s.getEnabled() && s.getUserId().equals(20L) && s.getOrgId().equals(30L)));
        verify(settingMapper).delete(any());
    }

    @Test
    void enablingOnlyDeletesRows() {
        when(notifyItemCache.getByCode("FMS_04")).thenReturn(item("FMS", "FMS_04", false));

        service.updateItem(user, "FMS_04", true);

        verify(settingMapper).delete(any());
        verify(settingMapper, never()).insert(any(MessageUserNotifySetting.class));
    }

    @Test
    void disablingGroupSkipsRequiredItems() {
        when(notifyItemCache.listByGroup("SYSTEM")).thenReturn(List.of(
                item("SYSTEM", "SYSTEM_01", true), item("SYSTEM", "SYSTEM_02", false), item("SYSTEM", "SYSTEM_03", false)));

        service.updateGroup(user, "SYSTEM", false);

        ArgumentCaptor<MessageUserNotifySetting> captor = ArgumentCaptor.forClass(MessageUserNotifySetting.class);
        verify(settingMapper, times(4)).insert(captor.capture());
        assertEquals(List.of("SYSTEM_02", "SYSTEM_02", "SYSTEM_03", "SYSTEM_03"),
                captor.getAllValues().stream().map(MessageUserNotifySetting::getItemCode).toList());
        verify(settingMapper).delete(any());
    }

    @Test
    void enablingGroupOnlyDeletesRows() {
        when(notifyItemCache.listByGroup("FMS")).thenReturn(List.of(item("FMS", "FMS_01", false), item("FMS", "FMS_02", false)));

        service.updateGroup(user, "FMS", true);

        verify(settingMapper).delete(any());
        verify(settingMapper, never()).insert(any(MessageUserNotifySetting.class));
    }

    @Test
    void unknownOrRequiredOnlyGroupIsRejected() {
        when(notifyItemCache.listByGroup("NOPE")).thenReturn(List.of());
        when(notifyItemCache.listByGroup("ONLY_REQ")).thenReturn(List.of(item("ONLY_REQ", "R_01", true)));

        assertThrows(ServiceException.class, () -> service.updateGroup(user, "NOPE", false));
        assertThrows(ServiceException.class, () -> service.updateGroup(user, "ONLY_REQ", false));
    }

    @Test
    void itemsAndModulesAreFilteredByMenuPermissions() {
        user.setMenuList(List.of(menu("srv:order"), menu("crm:private:all")));
        when(notifyItemCache.listItems()).thenReturn(List.of(
                item("CRM", "CRM_01", false, "crm:private:all"),
                item("SYSTEM", "SYSTEM_01", false, "admin:user:page"),
                item("SYSTEM", "SYSTEM_03", true, "srv:order"),
                item("HR", "HR_01", false, "hr:recruit:interview"),
                item("GENERAL", "GENERAL_01", false, "")));
        when(settingMapper.selectList(any())).thenReturn(List.of());

        NotifySettingVo vo = service.getSetting(user);

        assertEquals(List.of("CRM", "SYSTEM", "GENERAL"), vo.getGroups().stream().map(g -> g.getGroupCode()).toList());
        assertEquals(List.of("SYSTEM_03"), vo.getGroups().get(1).getItems().stream().map(NotifyItemVo::getItemCode).toList());
    }

    @Test
    void allPermissionSeesEverything() {
        user.setMenuList(List.of(menu("*:*:*")));
        when(notifyItemCache.listItems()).thenReturn(List.of(item("HR", "HR_01", false, "hr:recruit:interview")));
        when(settingMapper.selectList(any())).thenReturn(List.of());

        assertEquals(1, service.getSetting(user).getGroups().size());
    }

    @Test
    void invisibleItemCannotBeChanged() {
        user.setMenuList(List.of(menu("crm:private:all")));
        when(notifyItemCache.getByCode("HR_01")).thenReturn(item("HR", "HR_01", false, "hr:recruit:interview"));

        assertThrows(ServiceException.class, () -> service.updateItem(user, "HR_01", false));
        verify(settingMapper, never()).delete(any());
    }

    @Test
    void groupChangeOnlyTouchesVisibleItems() {
        user.setMenuList(List.of(menu("srv:order")));
        when(notifyItemCache.listByGroup("SYSTEM")).thenReturn(List.of(
                item("SYSTEM", "SYSTEM_01", false, "admin:user:page"),
                item("SYSTEM", "SYSTEM_04", false, "srv:order")));

        service.updateGroup(user, "SYSTEM", false);

        ArgumentCaptor<MessageUserNotifySetting> captor = ArgumentCaptor.forClass(MessageUserNotifySetting.class);
        verify(settingMapper, times(2)).insert(captor.capture());
        assertTrue(captor.getAllValues().stream().allMatch(row -> row.getItemCode().equals("SYSTEM_04")));
    }

    @Test
    void generalManagerRuleShowsOnlyToOrgGeneralManager() {
        MessageNotifyItem item = item("SYSTEM", "SYSTEM_02", false, "");
        item.setVisibleRule("GENERAL_MANAGER");
        Set<String> all = Set.of("*:*:*");

        assertFalse(MessageNotifySettingService.isVisible(item, user, grant(all)));
        user.setRoleList(List.of(role(RoleTypeEnum.GENERAL_MANAGER.getRoleType(), 99L)));
        assertFalse(MessageNotifySettingService.isVisible(item, user, grant(all)));
        user.setRoleList(List.of(role(RoleTypeEnum.GENERAL_MANAGER.getRoleType(), user.getOrgId())));
        assertTrue(MessageNotifySettingService.isVisible(item, user, grant(Set.of())));
    }

    @Test
    void notBaseVersionRuleHidesItemForBaseVersionTenant() {
        MessageNotifyItem item = item("GENERAL", "GENERAL_01", false, "");
        item.setVisibleRule("NOT_BASE_VERSION");

        user.setPvId(PvEnum.SAAS_BASE.getValue());
        assertFalse(MessageNotifySettingService.isVisible(item, user, grant(Set.of("*:*:*"))));
        user.setPvId(PvEnum.SAAS_BASE.getValue() + 1);
        assertTrue(MessageNotifySettingService.isVisible(item, user, grant(Set.of())));
    }

    @Test
    void ruleAndMenuPermissionMustBothMatch() {
        MessageNotifyItem item = item("GENERAL", "GENERAL_01", false, "crm:private:all");
        item.setVisibleRule("NOT_BASE_VERSION");
        user.setPvId(PvEnum.SAAS_BASE.getValue() + 1);

        assertFalse(MessageNotifySettingService.isVisible(item, user, grant(Set.of("srv:order"))));
        assertTrue(MessageNotifySettingService.isVisible(item, user, grant(Set.of("crm:private:all"))));
    }

    @Test
    void moduleGateNeedsAMenuUnderTheModule() {
        MessageNotifyItem item = item("WMS", "WMS_01", false, "biz:arrival_warn:list,biz:export:order:base:page");
        item.setModuleMenuIds("9");
        Set<String> salesOnly = Set.of("biz:export:order:base:page");

        assertFalse(MessageNotifySettingService.isVisible(item, user, new MessageNotifySettingService.Grant(salesOnly, Set.of(7L))));
        assertTrue(MessageNotifySettingService.isVisible(item, user, new MessageNotifySettingService.Grant(salesOnly, Set.of(7L, 9L))));
        assertFalse(MessageNotifySettingService.isVisible(item, user, new MessageNotifySettingService.Grant(Set.of("crm:private:all"), Set.of(9L))));
    }

    @Test
    void anyOfSeveralModulesIsEnough() {
        MessageNotifyItem item = item("GENERAL", "GENERAL_01", false, "");
        item.setModuleMenuIds("7, 112,74,8,9,10");

        assertTrue(MessageNotifySettingService.isVisible(item, user, new MessageNotifySettingService.Grant(Set.of(), Set.of(10L))));
        assertFalse(MessageNotifySettingService.isVisible(item, user, new MessageNotifySettingService.Grant(Set.of(), Set.of(5L, 16L))));
        assertTrue(MessageNotifySettingService.isVisible(item, user, grant(Set.of("*:*:*"))));
    }

    @Test
    void settingMapsUserMenusToModules() {
        user.setMenuList(List.of(menu(900L, "wms:inventory"), menu(700L, "biz:export:order:base:page")));
        when(notifyItemCache.moduleOf(900L)).thenReturn(9L);
        when(notifyItemCache.moduleOf(700L)).thenReturn(7L);
        MessageNotifyItem wms = item("WMS", "WMS_01", false, "biz:export:order:base:page");
        wms.setModuleMenuIds("9");
        MessageNotifyItem hr = item("HR", "HR_04", false, "");
        hr.setModuleMenuIds("11");
        when(notifyItemCache.listItems()).thenReturn(List.of(wms, hr));
        when(settingMapper.selectList(any())).thenReturn(List.of());

        assertEquals(List.of("WMS"), service.getSetting(user).getGroups().stream().map(g -> g.getGroupCode()).toList());
    }

    @Test
    void unknownRuleIsHidden() {
        MessageNotifyItem item = item("GENERAL", "GENERAL_01", false, "");
        item.setVisibleRule("NO_SUCH_RULE");

        assertFalse(MessageNotifySettingService.isVisible(item, user, grant(Set.of("*:*:*"))));
    }

    @Test
    void settingShowsRequiredItemEnabledEvenWithStaleDisabledRow() {
        when(notifyItemCache.listItems()).thenReturn(List.of(
                item("FMS", "FMS_04", false), item("SYSTEM", "SYSTEM_01", true)));
        when(settingMapper.selectList(any())).thenReturn(List.of(setting("FMS_04"), setting("SYSTEM_01")));
        when(preferenceMapper.selectOne(any())).thenReturn(null);

        NotifySettingVo vo = service.getSetting(user);

        assertTrue(vo.getShowUnreadBadge());
        assertEquals(List.of("FMS", "SYSTEM"), vo.getGroups().stream().map(g -> g.getGroupCode()).toList());
        NotifyItemVo fms = vo.getGroups().get(0).getItems().get(0);
        NotifyItemVo system = vo.getGroups().get(1).getItems().get(0);
        assertFalse(fms.getEnabled());
        assertTrue(system.getEnabled());
        assertTrue(system.getRequired());
        assertEquals("desc-FMS_04", fms.getItemDesc());
        assertEquals("sec-FMS_04", fms.getSectionName());
    }

    @Test
    void showingBadgeIsDefaultSoNoRowIsWritten() {
        service.updateBadge(user, true);
        verify(preferenceMapper).delete(any());
        verify(preferenceMapper, never()).insert(any(MessageUserPreference.class));

        service.updateBadge(user, false);
        ArgumentCaptor<MessageUserPreference> captor = ArgumentCaptor.forClass(MessageUserPreference.class);
        verify(preferenceMapper).insert(captor.capture());
        assertEquals("SHOW_UNREAD_BADGE", captor.getValue().getPrefKey());
        assertEquals("false", captor.getValue().getPrefValue());
    }

    @Test
    void hiddenBadgePreferenceIsRead() {
        MessageUserPreference preference = new MessageUserPreference();
        preference.setPrefValue("false");
        when(preferenceMapper.selectOne(any())).thenReturn(preference);

        assertFalse(service.getShowUnreadBadge(user));
    }

    @Test
    void resetDeletesAllSettingsAndPreferences() {
        service.reset(user);

        verify(settingMapper).delete(any());
        verify(preferenceMapper).delete(any());
    }

    private static MessageNotifyItem item(String group, String code, boolean required, String menuPerms) {
        MessageNotifyItem item = item(group, code, required);
        item.setMenuPerms(menuPerms);
        return item;
    }

    private static CurrUserMenuRespVo menu(String permission) {
        CurrUserMenuRespVo menu = new CurrUserMenuRespVo();
        menu.setPermission(permission);
        return menu;
    }

    private static MessageNotifySettingService.Grant grant(Set<String> permissions) {
        return new MessageNotifySettingService.Grant(permissions, Set.of());
    }

    private static CurrUserMenuRespVo menu(Long menuId, String permission) {
        CurrUserMenuRespVo menu = menu(permission);
        menu.setMenuId(menuId);
        return menu;
    }

    private static CurrUserRoleRespVo role(Integer roleType, Long orgId) {
        CurrUserRoleRespVo role = new CurrUserRoleRespVo();
        role.setRoleType(roleType);
        role.setOrgId(orgId);
        return role;
    }

    private static MessageNotifyItem item(String group, String code, boolean required) {
        MessageNotifyItem item = new MessageNotifyItem();
        item.setGroupCode(group);
        item.setGroupName(group);
        item.setItemCode(code);
        item.setItemName(code);
        item.setItemDesc("desc-" + code);
        item.setSectionName("sec-" + code);
        item.setIsRequired(required);
        return item;
    }

    private static MessageUserNotifySetting setting(String code) {
        MessageUserNotifySetting setting = new MessageUserNotifySetting();
        setting.setItemCode(code);
        setting.setChannel("POPUP");
        setting.setEnabled(false);
        return setting;
    }
}
