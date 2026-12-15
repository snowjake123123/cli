package com.huake.erp.flashnote.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteAuditLogMapper;
import com.huake.erp.flashnote.controller.FlashNoteController;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteRelationMapper;
import com.huake.erp.flashnote.entity.FlashNoteRelation;
import com.huake.erp.flashnote.dao.FlashNoteRelationTargetMapper;
import com.huake.erp.flashnote.dao.FlashNoteTranscriptMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteAuditLog;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.entity.FlashNoteTranscript;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationService;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationType;
import com.huake.erp.flashnote.vo.req.FlashNotePageReq;
import com.huake.erp.flashnote.vo.resp.FlashNoteTargetResp;
import com.huake.erp.flashnote.vo.resp.FlashNoteCardResp;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Collection;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 业务详情、云记权限、概览及记录人快照的接口回归。
 *
 * @author kian
 * @since 2026-11-23
 */
class FlashNoteQueryServiceTest {
    private final FlashNoteQueryService service = new FlashNoteQueryService();
    private final FlashNotePermissionService permissions = spy(new FlashNotePermissionService());
    private final FlashNoteRelationService objects = mock(FlashNoteRelationService.class);
    private final FlashNoteMapper notes = mock(FlashNoteMapper.class);
    private final FlashNoteTranscriptMapper transcripts = mock(FlashNoteTranscriptMapper.class);
    private final FlashNoteSummaryService summaries = mock(FlashNoteSummaryService.class);
    private final FlashNoteRelationMapper relations = mock(FlashNoteRelationMapper.class);
    private final FlashNoteTranscriptService transcriptService = mock(FlashNoteTranscriptService.class);
    private final FlashNote note = new FlashNote();

    /** 初始化真实权限、关联展示和 Mapper 替身。 */
    @BeforeEach
    void setup() {
        for (Class<?> type : List.of(FlashNote.class, FlashNoteAuditLog.class, FlashNoteRelation.class, FlashNoteTranscript.class, SysUser.class)) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), type);
        }
        SecurityUserInfo actor = SecurityUserInfo.build(1L, 2L, 3L);
        SecurityUtil.setUser(actor);
        ReflectionTestUtils.setField(service, "permissionService", permissions);
        ReflectionTestUtils.setField(permissions, "flashNoteMapper", notes);
        ReflectionTestUtils.setField(service, "flashNoteMapper", notes);
        ReflectionTestUtils.setField(service, "relationService", objects);
        ReflectionTestUtils.setField(service, "summaryService", summaries);
        ReflectionTestUtils.setField(service, "transcriptMapper", transcripts);
        FlashNoteLinkService links = new FlashNoteLinkService();
        ReflectionTestUtils.setField(links, "relationMapper", relations);
        ReflectionTestUtils.setField(links, "relationService", objects);
        ReflectionTestUtils.setField(service, "linkService", links);
        ReflectionTestUtils.setField(service, "pointsService", mock(FlashNotePointsService.class));
        ReflectionTestUtils.setField(service, "storage", mock(FlashNoteStorage.class));
        ReflectionTestUtils.setField(service, "transcriptService", transcriptService);
        ReflectionTestUtils.setField(service, "auditService", mock(FlashNoteAuditService.class));
        SysUserService users = mock(SysUserService.class);
        ReflectionTestUtils.setField(service, "userService", users);
        SysUser creator = new SysUser();
        creator.setUserId(4L);
        creator.setRealName("最新姓名");
        when(users.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(creator));
        note.setNoteId(5L);
        note.setTenantId(1L);
        note.setOrgId(2L);
        note.setCreateBy(4L);
        note.setCreateName("Meta");
        note.setTitle("关联录音");
        note.setStatus("FAILED");
        note.setFailReason("内部失败信息");
        note.setAudioFileId(9L);
        FlashNoteSummary summary = new FlashNoteSummary();
        summary.setSummary("纪要正文");
        summary.setKeyPoints("[\"要点\"]");
        summary.setTodos("[{\"content\":\"待办\"}]");
        when(summaries.byNotes(any())).thenReturn(Map.of(5L, summary));
    }

    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    /**
     * 允许读取指定类型的业务详情入口。
     *
     * @param type 业务类型
     */
    private void allowObject(String type) {
        FlashNoteTargetResp target = new FlashNoteTargetResp();
        target.setObjectType(type);
        when(objects.resolveVisible(type, 8L)).thenReturn(target);
    }

    /** 验证会议可读人可读纪要且详情入口另行鉴权。 */
    @Test
    void meetingReaderWithoutMenuGetsMinutesAndCannotOpenDetails() {
        allowObject("MEETING");
        when(notes.selectList(any())).thenReturn(List.of(note));
        var card = service.byObject("MEETING", 8L).get(0);
        assertEquals("纪要正文", card.getSummary());
        assertEquals(List.of("要点"), card.getKeyPoints());
        assertEquals(1, card.getTodoCount());
        assertFalse(card.getViewable());
        assertFalse(card.getEditable());
        assertNull(card.getRetryAction());
        assertThrows(ServiceException.class, () -> permissions.require(FlashNotePermissionService.PERM_VIEW, "AI 云记"));
        FlashNoteController controller = new FlashNoteController();
        ReflectionTestUtils.setField(controller, "permissionService", permissions);
        ReflectionTestUtils.setField(controller, "queryService", service);
        when(notes.selectOne(any())).thenReturn(note);
        assertEquals(FlashNoteErrorCode.NO_PERMISSION, assertThrows(ServiceException.class, () -> controller.detail(5L)).getResultCode());
        verify(notes, never()).selectOne(any());
    }

    @Test
    void businessReaderWithMenuOutsideNoteScopeGetsMetadataOnly() {
        allowObject("CUSTOMER");
        doReturn(true).when(permissions).has(FlashNotePermissionService.PERM_VIEW);
        when(notes.selectList(any())).thenReturn(List.of(note), List.of());
        var card = service.byObject("CUSTOMER", 8L).get(0);
        assertEquals("最新姓名", card.getCreateName());
        assertEquals("关联录音", card.getTitle());
        assertFalse(card.getViewable());
        assertFalse(card.getEditable());
        assertFalse(card.getRetryable());
        assertNull(card.getRetryAction());
        assertNull(card.getSummary());
        assertNull(card.getTopic());
        assertNull(card.getKeyPoints());
        assertNull(card.getTodos());
        assertNull(card.getTodoCount());
        assertNull(card.getFailReason());
        assertNull(card.getAudioAvailable());
    }

    /** 验证会议邀请按切换后的用户及组织部门匹配。 */
    @Test
    void meetingInvitationUsesUserIdentityAndDirectAndAncestorDepartments() {
        FlashNoteRelationService resolver = new FlashNoteRelationService();
        SysUserDeptService membership = mock(SysUserDeptService.class);
        SysDeptService departments = mock(SysDeptService.class);
        var roles = mock(SysRoleDataPermissionService.class);
        var targets = mock(FlashNoteRelationTargetMapper.class);
        ReflectionTestUtils.setField(resolver, "userDeptService", membership);
        ReflectionTestUtils.setField(resolver, "deptService", departments);
        ReflectionTestUtils.setField(resolver, "targetMapper", targets);
        ReflectionTestUtils.setField(resolver, "roleDataPermissionService", roles);
        var actor = SecurityUserInfo.build(1L, 2L, 99L);
        actor.setOriginalUser(SecurityUserInfo.build(1L, 2L, 3L));
        var menu = new CurrUserMenuRespVo();
        menu.setPermission(FlashNoteRelationType.MEETING.getMenuPermission());
        actor.setMenuList(List.of(menu));
        SecurityUtil.setUser(actor);
        var direct = new SysDept();
        direct.setDeptId(11L);
        when(membership.getDeptByUserIds(Set.of(99L))).thenReturn(Set.of(direct));
        var parent = new SysDept();
        parent.setDeptId(10L);
        parent.setOrgId(2L);
        var child = new SysDept();
        child.setDeptId(11L);
        child.setOrgId(2L);
        when(departments.getParentDepts(List.of(11L))).thenReturn(List.of(child, parent));
        var target = new FlashNoteTargetResp();
        when(targets.meetings(null, 99L, List.of(11L, 10L), 1, Set.of(8L), 2L, 1L)).thenReturn(List.of(target));
        assertEquals(target, resolver.resolveVisible("MEETING", 8L));

        var configuration = new MybatisConfiguration();
        configuration.addMapper(FlashNoteRelationTargetMapper.class);
        var statement = configuration.getMappedStatement(FlashNoteRelationTargetMapper.class.getName() + ".meetings");
        String sql = statement.getBoundSql(Map.of("userId", 99L, "deptIds", List.of(11L, 10L), "objectIds", Set.of(8L))).getSql();
        assertTrue(sql.contains("b.moderator_id = ?"));
        assertTrue(sql.contains("u.dept_or_usr_type = 1 AND u.dept_or_usr_id = ?"));
        assertTrue(sql.contains("u.dept_or_usr_type = 0 AND u.dept_or_usr_id IN"));
    }

    /** 验证无对象权限时直接终止读取。 */
    @Test
    void businessObjectDenialStopsBeforeReadingNotes() {
        when(objects.resolveVisible("CUSTOMER", 8L)).thenThrow(new ServiceException(FlashNoteErrorCode.RELATION_TARGET_NOT_ACCESSIBLE));
        assertThrows(ServiceException.class, () -> service.byObject("CUSTOMER", 8L));
        verifyNoInteractions(notes, summaries);
    }

    @Test
    void visibleParticipantGetsBodyButCannotEdit() {
        allowObject("CUSTOMER");
        doReturn(true).when(permissions).has(FlashNotePermissionService.PERM_VIEW);
        when(notes.selectList(any())).thenReturn(List.of(note), List.of(note));
        var card = service.byObject("CUSTOMER", 8L).get(0);
        assertTrue(card.getViewable());
        assertFalse(card.getEditable());
        assertEquals("纪要正文", card.getSummary());
    }

    /** 验证卡片与详情从同一素材推导重试动作。 */
    @Test
    void pageOwnerCanRetryFromTranscriptOrAudio() {
        note.setCreateBy(3L);
        Page<FlashNote> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(note));
        doReturn(page).when(notes).selectPage(any(), any());
        FlashNoteTranscript row = new FlashNoteTranscript();
        row.setNoteId(5L);
        when(transcripts.selectList(any())).thenReturn(List.of(row), List.of());
        when(notes.selectOne(any())).thenReturn(note);
        when(transcriptService.list(5L)).thenReturn(List.of(row), List.of());
        // 录音是否可用：列表和详情用同一判断（有效关联）
        var storage = (FlashNoteStorage) ReflectionTestUtils.getField(service, "storage");
        when(storage.withAudio(any())).thenReturn(Set.of(5L));
        when(storage.audio(note)).thenReturn(new FlashNoteStorage.Audio("1/2/FLASH_NOTE/a_9.mp3", "mp3", 1L));
        var card = service.page(new FlashNotePageReq()).getRecords().get(0);
        assertTrue(card.getViewable());
        assertTrue(card.getEditable());
        assertTrue(card.getRetryable());
        assertEquals("RESUMMARIZE", card.getRetryAction());
        var detail = service.refreshed(5L).getNote();
        assertEquals(card.getRetryAction(), detail.getRetryAction());
        assertEquals(card.getRetryable(), detail.getRetryable());
        var audioOnly = service.page(new FlashNotePageReq()).getRecords().get(0);
        assertEquals("RETRANSCRIBE", audioOnly.getRetryAction());
        assertEquals(audioOnly.getRetryAction(), service.refreshed(5L).getNote().getRetryAction());
        note.setFailReason(FlashNoteStage.NO_SPEECH_REASON);
        assertFalse(service.page(new FlashNotePageReq()).getRecords().get(0).getRetryable());
        note.setFailReason(null);
        note.setAudioCleaned(true);
        assertFalse(service.page(new FlashNotePageReq()).getRecords().get(0).getRetryable());
    }

    /** 验证单次概览聚合使用业务筛选且避免搜索关联对象名。 */
    @Test
    void overviewAppliesSearchContextAndOwnerBeforeSingleAggregation() {
        when(notes.selectMaps(any())).thenAnswer(call -> {
            LambdaQueryWrapper<FlashNote> query = call.getArgument(0);
            String filters = query.getSqlSegment();
            assertTrue(filters.contains("fn_note_relation"));
            assertTrue(filters.contains("r.object_type"));
            assertTrue(filters.contains("fn_note_summary"));
            assertTrue(filters.contains("create_by"));
            assertTrue(filters.contains("u.real_name"));
            assertFalse(filters.contains("r.object_name"));
            assertTrue(filters.contains("fn_note_participant"));
            assertFalse(filters.contains("status"));
            assertTrue(query.getParamNameValuePairs().containsValue("MEETING"));
            assertTrue(query.getParamNameValuePairs().containsValue("%报价%"));
            assertTrue(query.getSqlSelect().contains("AS processing"));
            return List.of(Map.of("total", 2, "processing", 1));
        });
        assertEquals(Map.of("total", 2L, "processing", 1L, "unlinked", 0L, "failed", 0L, "audioCleaned", 0L, "textCleaned", 0L),
                service.overview("报价", "MEETING", true));
        verify(notes).selectMaps(any());
    }

    /** 验证详情查看留痕保留实际操作人身份。 */
    @Test
    void switchedAccountAuditsViewAsOriginalOperator() {
        SecurityUserInfo actor = SecurityUserInfo.build(1L, 2L, 99L);
        actor.setRealName("Meta");
        SecurityUserInfo original = SecurityUserInfo.build(1L, 2L, 3L);
        original.setRealName("原操作人");
        actor.setOriginalUser(original);
        SecurityUtil.setUser(actor);
        var audit = new FlashNoteAuditService();
        var logs = mock(FlashNoteAuditLogMapper.class);
        ReflectionTestUtils.setField(audit, "auditLogMapper", logs);
        audit.recordView(5L);
        ArgumentCaptor<FlashNoteAuditLog> entry = ArgumentCaptor.forClass(FlashNoteAuditLog.class);
        verify(logs).insert(entry.capture());
        assertEquals(3L, entry.getValue().getOperatorId());
        assertEquals("原操作人", entry.getValue().getOperatorName());
    }

    /** 各读取入口使用被切换账号的数据范围，本人卡片也禁用写操作。 */
    @Test
    void switchedAccountUsesTargetScopeAcrossReads() {
        SecurityUserInfo actor = SecurityUserInfo.build(1L, 2L, 99L);
        actor.setOriginalUser(SecurityUserInfo.build(1L, 2L, 777L));
        var view = new CurrUserMenuRespVo();
        view.setPermission(FlashNotePermissionService.PERM_VIEW);
        view.setMenuId(80L);
        actor.setMenuList(List.of(view));
        SecurityUtil.setUser(actor);
        ReflectionTestUtils.setField(permissions, "roleDataPermissionService", mock(SysRoleDataPermissionService.class));
        var controller = new FlashNoteController();
        ReflectionTestUtils.setField(controller, "permissionService", permissions);
        ReflectionTestUtils.setField(controller, "queryService", service);
        assertEquals(Set.of(99L), permissions.scope().creators());
        assertTrue(permissions.scope().switched());
        note.setCreateBy(99L);
        FlashNote originalPrivate = new FlashNote();
        originalPrivate.setNoteId(6L);
        originalPrivate.setCreateBy(777L);
        List<FlashNote> fixtures = List.of(note, originalPrivate);
        FlashNotePageReq filters = new FlashNotePageReq();
        filters.setOnlyMine(true);
        filters.setBeginDate("2026-11-01");
        filters.setEndDate("2026-11-20");
        filters.setRelateState("UNLINKED");
        when(notes.selectPage(any(), any())).thenAnswer(call -> {
            LambdaQueryWrapper<FlashNote> wrapper = call.getArgument(1);
            assertTargetScope(wrapper, true);
            Page<FlashNote> page = call.getArgument(0);
            page.setRecords(fixtures.stream().filter(n -> wrapper.getParamNameValuePairs().containsValue(n.getCreateBy())).toList());
            return page;
        });
        var cards = controller.page(filters).getData().getRecords();
        assertEquals(List.of(5L), cards.stream().map(FlashNoteCardResp::getNoteId).toList());
        var card = cards.get(0);
        assertFalse(card.getEditable());
        assertFalse(card.getOwner());
        assertFalse(card.getRetryable());
        assertNull(card.getRetryAction());
        when(notes.selectMaps(any())).thenAnswer(call -> {
            LambdaQueryWrapper<FlashNote> wrapper = call.getArgument(0);
            assertTargetScope(wrapper, true);
            assertTrue(wrapper.getSqlSegment().contains("create_time >="));
            assertTrue(wrapper.getSqlSegment().contains("create_time <="));
            assertTrue(wrapper.getSqlSegment().contains("NOT EXISTS"));
            return List.of(Map.of("total", 1));
        });
        assertEquals(1L, controller.overview(null, null, true, filters.getBeginDate(), filters.getEndDate(), "UNLINKED").getData().get("total"));
        when(notes.selectOne(any())).thenAnswer(call -> {
            LambdaQueryWrapper<FlashNote> wrapper = call.getArgument(0);
            assertTargetScope(wrapper, false);
            var params = wrapper.getParamNameValuePairs().values();
            return fixtures.stream().filter(n -> params.contains(n.getNoteId()) && params.contains(n.getCreateBy())).findFirst().orElse(null);
        });
        var detail = controller.detail(5L).getData().getNote();
        assertFalse(detail.getEditable());
        assertFalse(detail.getOwner());
        assertFalse(detail.getRetryable());
        assertNull(detail.getRetryAction());
        assertEquals(FlashNoteErrorCode.NOTE_NOT_VIEWABLE, assertThrows(ServiceException.class, () -> controller.detail(6L)).getResultCode());
        allowObject("MEETING");
        when(notes.selectList(any())).thenReturn(List.of(note)).thenAnswer(call -> {
            assertTargetScope(call.getArgument(0), false);
            return List.of(note);
        });
        var linked = controller.byObject("MEETING", 8L).getData().get(0);
        assertTrue(linked.getViewable());
        assertFalse(linked.getEditable());
        assertFalse(linked.getOwner());
        assertFalse(linked.getRetryable());
        LambdaQueryWrapper<FlashNote> editable = new LambdaQueryWrapper<>();
        permissions.applyEditable(editable, permissions.scope());
        assertTrue(editable.getSqlSegment().contains("1 = 0"));
    }

    /**
     * 核对查询中的创建人、参与人以及「只看我的」绑定参数。
     *
     * @param wrapper 实际发送至 Mapper 的条件
     * @param onlyMine 是否另有限定创建人的条件
     */
    private static void assertTargetScope(AbstractWrapper<?, ?, ?> wrapper, boolean onlyMine) {
        String sql = wrapper.getSqlSegment();
        assertTrue(sql.contains("create_by IN"));
        assertTrue(sql.contains("p.user_id ="));
        Collection<Object> params = wrapper.getParamNameValuePairs().values();
        assertFalse(params.contains(777L));
        assertEquals(onlyMine ? 3L : 2L, params.stream().filter(Long.valueOf(99L)::equals).count());
    }

    /** 菜单可打开的业务详情中，跨业务对象仍按自己的权限展示。 */
    @Test
    void byObjectMasksOtherBusinessAndLegacyContextInOneBatch() {
        allowObject("MEETING");
        FlashNote legacy = new FlashNote();
        legacy.setNoteId(6L);
        legacy.setCreateBy(4L);
        legacy.setContextType("CUSTOMER");
        legacy.setContextId(31L);
        legacy.setContextName("历史客户名称");
        when(notes.selectList(any())).thenReturn(List.of(note, legacy));
        FlashNoteRelation hidden = relation(11L, 30L, "CUSTOMER", "9527客户名称");
        when(relations.selectList(any())).thenReturn(List.of(hidden));
        var cards = service.byObject("MEETING", 8L);
        assertFalse(cards.get(0).getViewable());
        assertEquals("******名称", cards.get(0).getContextName());
        assertEquals("客户", cards.get(0).getContextTypeName());
        assertEquals(1, cards.get(0).getRelationCount());
        assertEquals("****名称", cards.get(1).getContextName());
        assertEquals(0, cards.get(1).getRelationCount());
        verify(objects).accessibleIds(Map.of("CUSTOMER", Set.of(30L, 31L)));
    }

    /** 详情中保留关联行 ID，无权对象隐藏目标 ID 和名称，有权对象可正常跳转。 */
    @Test
    void detailRedactsOnlyInaccessibleRelations() {
        when(notes.selectOne(any())).thenReturn(note);
        when(relations.selectList(any())).thenReturn(List.of(relation(11L, 30L, "CUSTOMER", "9527客户名称"),
                relation(12L, 40L, "SUPPLIER", "采购供货商")));
        when(objects.accessibleIds(any())).thenReturn(Map.of("SUPPLIER", Set.of(40L)));
        var rows = service.refreshed(5L).getRelations();
        assertEquals(11L, rows.get(0).getId());
        assertFalse(rows.get(0).getAccessible());
        assertNull(rows.get(0).getObjectId());
        assertEquals("******名称", rows.get(0).getObjectName());
        assertTrue(rows.get(1).getAccessible());
        assertEquals(40L, rows.get(1).getObjectId());
        assertEquals("采购供货商", rows.get(1).getObjectName());
    }

    /**
     * 创建云记关联测试数据。
     *
     * @param id 关联记录 ID
     * @param objectId 目标 ID
     * @param type 业务类型
     * @param name 名称快照
     * @return 测试记录
     */
    private FlashNoteRelation relation(long id, long objectId, String type, String name) {
        FlashNoteRelation row = new FlashNoteRelation();
        row.setNoteId(note.getNoteId());
        row.setId(id);
        row.setObjectId(objectId);
        row.setObjectType(type);
        row.setObjectName(name);
        return row;
    }

    /** 名称脱敏按码点计数，保留尾部完整的补充平面字符。 */
    @Test
    void maskNamesByCodePoint() {
        assertEquals("", FlashNoteLinkService.maskObjectName(null));
        assertEquals("", FlashNoteLinkService.maskObjectName(""));
        assertEquals("", FlashNoteLinkService.maskObjectName("  "));
        assertEquals("**", FlashNoteLinkService.maskObjectName("猫"));
        assertEquals("**", FlashNoteLinkService.maskObjectName("😀猫"));
        assertEquals("*😀猫", FlashNoteLinkService.maskObjectName("😀😀猫"));
        assertEquals("***货商", FlashNoteLinkService.maskObjectName("采购供货商"));
        assertEquals("******名称", FlashNoteLinkService.maskObjectName("9527客户名称"));
    }

    /** 历史解绑审计的明文快照不会通过日志列表返回。 */
    @Test
    void auditListRedactsLegacyUnlinkDetails() {
        FlashNoteAuditService audit = new FlashNoteAuditService();
        FlashNoteAuditLogMapper logs = mock(FlashNoteAuditLogMapper.class);
        ReflectionTestUtils.setField(audit, "auditLogMapper", logs);
        FlashNoteAuditLog legacy = new FlashNoteAuditLog();
        legacy.setAction("UNRELATE");
        legacy.setDetail("取消关联：历史客户名称");
        FlashNoteAuditLog current = new FlashNoteAuditLog();
        current.setAction("UNRELATE");
        current.setDetail("取消关联（客户）");
        when(logs.selectList(any())).thenReturn(List.of(legacy, current));
        var rows = audit.list(5L);
        assertEquals("取消关联", rows.get(0).getDetail());
        assertEquals("取消关联（客户）", rows.get(1).getDetail());
    }
}
