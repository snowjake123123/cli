package com.huake.erp.flashnote.service.relation;

import cn.hutool.core.map.MapUtil;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteRelationTargetMapper;
import com.huake.erp.flashnote.vo.resp.FlashNoteTargetResp;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import org.apache.ibatis.annotations.Param;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 使用 Mapper 实际生成的 SQL 验证选单与历史可见性的差别。
 *
 * @author kian
 * @since 2026-11-23
 */
class FlashNoteRelationServiceTest {
    /** 对外的业务编码（与菜单分开写死，防止两边一起漏掉） */
    private static final List<String> RELATION_CODES = List.of("SUPPLIER", "CUSTOMER", "CARRIER");
    /** 当前用户有菜单权限的业务 */
    private static final List<FlashNoteRelationType> MENU_TYPES = List.of(FlashNoteRelationType.CUSTOMER,
            FlashNoteRelationType.SUPPLIER, FlashNoteRelationType.CARRIER);

    private final MybatisConfiguration configuration = new MybatisConfiguration();
    private final FlashNoteRelationService service = new FlashNoteRelationService();
    private final FlashNoteRelationTargetMapper targets = mock(FlashNoteRelationTargetMapper.class, this::recycledTargets);

    /** 配置三个业务菜单，相同角色范围内各有一个已回收的对象。 */
    @BeforeEach
    void setup() {
        configuration.addMapper(FlashNoteRelationTargetMapper.class);
        SecurityUserInfo actor = SecurityUserInfo.build(1L, 2L, 99L);
        actor.setMenuList(MENU_TYPES.stream().map(this::menu).toList());
        SecurityUtil.setUser(actor);
        var roles = mock(SysRoleDataPermissionService.class);
        when(roles.getCurrentUserAuthScopeUser(eq(actor), any())).thenReturn(Set.of(99L));
        ReflectionTestUtils.setField(service, "roleDataPermissionService", roles);
        ReflectionTestUtils.setField(service, "targetMapper", targets);
    }

    /** 清理线程身份。 */
    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    /**
     * 生成业务菜单。
     *
     * @param type 业务类型
     * @return 有权访问的菜单
     */
    private CurrUserMenuRespVo menu(FlashNoteRelationType type) {
        var menu = new CurrUserMenuRespVo();
        menu.setPermission(type.getMenuPermission());
        menu.setMenuId(12L);
        return menu;
    }

    /**
     * 渲染生产 Mapper SQL，按实际状态条件返回回收站测试对象。
     *
     * @param call Mapper 调用
     * @return SQL 可查到的对象
     */
    private Object recycledTargets(InvocationOnMock call) {
        var method = call.getMethod();
        if (method.getDeclaringClass() == Object.class) {
            return "relation target mapper";
        }
        Map<String, Object> params = MapUtil.newHashMap(method.getParameterCount());
        for (int i = 0; i < method.getParameterCount(); i++) {
            params.put(method.getParameters()[i].getAnnotation(Param.class).value(), call.getArgument(i));
        }
        String sql = configuration.getMappedStatement(FlashNoteRelationTargetMapper.class.getName() + "." + method.getName())
                .getBoundSql(params).getSql().replaceAll("\\s+", " ");
        assertTrue(sql.contains("b.tenant_id = ? AND b.org_id = ?"));
        assertTrue(sql.contains("99"));
        String active = "customers".equals(method.getName()) ? "b.recycle_type = 0" : "b.status = 0";
        boolean selectable = (boolean) params.get("selectableOnly");
        assertEquals(selectable, sql.contains(active));
        Collection<?> ids = (Collection<?>) params.get("objectIds");
        if (ids != null) {
            assertTrue(sql.contains(" IN "));
            assertEquals(ids.size() + 3, sql.chars().filter(ch -> ch == '?').count());
        }
        FlashNoteTargetResp row = new FlashNoteTargetResp();
        row.setObjectId(8L);
        return sql.contains(active) ? List.of() : List.of(row);
    }

    /** 选单与新建关联过滤无效状态，原对象入口仍可读取历史关联。 */
    @Test
    void selectableExcludesRecycledButHistoricalAccessRemains() {
        for (String type : RELATION_CODES) {
            assertTrue(service.targets(type, null).isEmpty());
            assertEquals(FlashNoteErrorCode.RELATION_TARGET_NOT_ACCESSIBLE,
                    assertThrows(ServiceException.class, () -> service.resolveForLink(type, 8L)).getResultCode());
            assertEquals(type, service.resolveVisible(type, 8L).getObjectType());
        }
    }

    /** 两个客户一起查一次，缺失菜单与未知业务返回空集。 */
    @Test
    void batchesVisibleIdsAndSkipsUnavailableMenus() {
        var ids = service.accessibleIds(Map.of("CUSTOMER", List.of(8L, 9L, 9L), "INTERVIEW", List.of(8L), "OLD", List.of(9L)));
        assertEquals(Set.of(8L), ids.get("CUSTOMER"));
        assertFalse(ids.get("CUSTOMER").contains(9L));
        assertEquals(Set.of(), ids.get("INTERVIEW"));
        assertEquals(Set.of(), ids.get("OLD"));
        verify(targets).customers(eq(null), any(), eq(2), eq(Set.of(8L, 9L)), eq(2L), eq(1L), eq(false));
        verifyNoMoreInteractions(targets);
    }
}
