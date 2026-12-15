package com.huake.erp.flashnote.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * AI 云记多组织隔离测试：租户管理员不能使用云记，组织总经理与全量角色数据权限均限制在当前组织内
 *
 * @since 2026-11-20
 */
class FlashNotePermissionServiceTest {

    private final SysRoleDataPermissionService roleDataPermissionService = Mockito.mock(SysRoleDataPermissionService.class);
    private FlashNotePermissionService service;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), FlashNote.class);
    }

    @BeforeEach
    void setUp() throws Exception {
        service = new FlashNotePermissionService();
        Field f = FlashNotePermissionService.class.getDeclaredField("roleDataPermissionService");
        f.setAccessible(true);
        f.set(service, roleDataPermissionService);
    }

    @AfterEach
    void tearDown() {
        SecurityUtil.clearUser();
    }

    @Test
    void orgGeneralManagerIsRestrictedToOwnOrg() {
        SecurityUserInfo gm = user(1L, 10L, 100L, false);
        CurrUserRoleRespVo role = new CurrUserRoleRespVo();
        role.setOrgId(10L);
        role.setRoleType(RoleTypeEnum.GENERAL_MANAGER.getRoleType());
        gm.setRoleList(List.of(role));
        SecurityUtil.setUser(gm);

        FlashNotePermissionService.Scope scope = service.scope();
        assertTrue(scope.all());
        assertEquals(10L, scope.orgId());

        FlashNote ownOrgNote = note(10L, 200L);
        FlashNote otherOrgNote = note(20L, 200L);
        assertTrue(service.canEdit(ownOrgNote, scope));
        FlashNote otherTenant = note(10L, 200L);
        otherTenant.setTenantId(2L);
        assertFalse(service.canEdit(otherTenant, scope));
        assertFalse(service.canEdit(otherOrgNote, scope));

        LambdaQueryWrapper<FlashNote> editable = new LambdaQueryWrapper<>();
        service.applyEditable(editable, scope);
        assertTrue(editable.getSqlSegment().contains("org_id ="));
        assertTrue(editable.getParamNameValuePairs().containsValue(10L));

        LambdaQueryWrapper<FlashNote> visible = new LambdaQueryWrapper<>();
        service.applyVisible(visible, scope);
        assertTrue(visible.getSqlSegment().contains("org_id ="));
        assertTrue(visible.getParamNameValuePairs().containsValue(10L));
    }

    @Test
    void tenantAdminCannotUseFlashNote() {
        SecurityUtil.setUser(user(1L, 10L, 100L, true));
        assertFalse(service.has(FlashNotePermissionService.PERM_VIEW));
        assertThrows(ServiceException.class, service::scope);
    }

    @Test
    void missingOrgCannotUseFlashNote() {
        SecurityUtil.setUser(user(1L, null, 100L, false));
        assertFalse(service.has(FlashNotePermissionService.PERM_VIEW));
        assertThrows(ServiceException.class, service::scope);
    }

    @Test
    void scopeAllRolePermissionStillEnforcesOrgId() {
        SecurityUserInfo normal = user(1L, 10L, 100L, false);
        CurrUserMenuRespVo menu = new CurrUserMenuRespVo();
        menu.setMenuId(88L);
        menu.setPermission(FlashNotePermissionService.PERM_VIEW);
        normal.setMenuList(List.of(menu));
        SecurityUtil.setUser(normal);
        when(roleDataPermissionService.getCurrentUserAuthScopeUser(normal, "88")).thenReturn(Set.of(0L));

        FlashNotePermissionService.Scope scope = service.scope();
        assertTrue(scope.all());
        assertEquals(10L, scope.orgId());
        assertFalse(service.canEdit(note(99L, 100L), scope));
        assertTrue(service.canEdit(note(10L, 999L), scope));
    }

    private static SecurityUserInfo user(Long tenantId, Long orgId, Long userId, boolean tenantAdmin) {
        SecurityUserInfo u = SecurityUserInfo.build(tenantId, orgId, userId);
        u.setIsTenantAdmin(tenantAdmin);
        u.setOriginalUser(SecurityUserInfo.build(tenantId, orgId, userId));
        return u;
    }

    private static FlashNote note(Long orgId, Long createBy) {
        FlashNote note = new FlashNote();
        note.setTenantId(1L);
        note.setOrgId(orgId);
        note.setCreateBy(createBy);
        return note;
    }
}
