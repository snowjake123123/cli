package com.huake.erp.flashnote.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteRelationMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteRelation;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationService;
import com.huake.erp.flashnote.vo.resp.FlashNoteTargetResp;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 验证关联记录、主对象快照、解绑审计及账号只读边界。
 *
 * @author kian
 * @since 2026-11-23
 */
class FlashNoteRelationWriterTest {
    private final FlashNoteRelationWriter writer = new FlashNoteRelationWriter();
    private final FlashNoteMapper notes = mock(FlashNoteMapper.class);
    private final FlashNoteRelationMapper relations = mock(FlashNoteRelationMapper.class);
    private final FlashNoteRelationService targets = mock(FlashNoteRelationService.class);
    private final FlashNoteAuditService audit = mock(FlashNoteAuditService.class);
    private final FlashNote note = new FlashNote();
    private final FlashNoteRelation first = new FlashNoteRelation();

    /** 准备本人的云记和第一条关联。 */
    @BeforeEach
    void setup() {
        for (Class<?> type : List.of(FlashNote.class, FlashNoteRelation.class)) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), type);
        }
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        FlashNotePermissionService permissions = new FlashNotePermissionService();
        ReflectionTestUtils.setField(permissions, "flashNoteMapper", notes);
        ReflectionTestUtils.setField(writer, "permissionService", permissions);
        ReflectionTestUtils.setField(writer, "relationMapper", relations);
        ReflectionTestUtils.setField(writer, "noteMapper", notes);
        ReflectionTestUtils.setField(writer, "relationService", targets);
        ReflectionTestUtils.setField(writer, "auditService", audit);
        note.setNoteId(4L);
        when(notes.selectOne(any())).thenReturn(note);
        first.setId(7L);
        first.setNoteId(4L);
        first.setObjectType("CUSTOMER");
        first.setObjectId(8L);
        first.setObjectName("客户原名");
        FlashNoteTargetResp target = new FlashNoteTargetResp();
        target.setObjectType("CUSTOMER");
        target.setObjectName(first.getObjectName());
        when(targets.resolveForLink("CUSTOMER", 8L)).thenReturn(target);
        when(relations.selectById(7L)).thenReturn(first);
    }

    /** 清理线程身份。 */
    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    /** 新建时用已鉴权名称写关联，并同步三个主对象字段。 */
    @Test
    void firstLinkSetsPrimaryContext() {
        when(relations.selectOne(any())).thenReturn(first);
        assertTrue(writer.link(4L, "CUSTOMER", 8L, true));
        var inserted = ArgumentCaptor.forClass(FlashNoteRelation.class);
        verify(relations).insert(inserted.capture());
        assertEquals(4L, inserted.getValue().getNoteId());
        assertEquals(8L, inserted.getValue().getObjectId());
        assertEquals("客户原名", inserted.getValue().getObjectName());
        assertTrue(inserted.getValue().getAutoFlag());
        assertContext("CUSTOMER", 8L, "客户原名");
    }

    /** 手动关联仍需报告失权，自动关联的其他错误也须上抛。 */
    @Test
    void propagatesManualAccessDenialAndInvalidAutoTarget() {
        when(targets.resolveForLink("CUSTOMER", 8L)).thenThrow(new ServiceException(FlashNoteErrorCode.NO_PERMISSION));
        assertEquals(FlashNoteErrorCode.NO_PERMISSION,
                assertThrows(ServiceException.class, () -> writer.link(4L, "CUSTOMER", 8L, false)).getResultCode());
        when(targets.resolveForLink("CUSTOMER", null)).thenThrow(new ServiceException(FlashNoteErrorCode.RELATION_TARGET_REQUIRED));
        assertEquals(FlashNoteErrorCode.RELATION_TARGET_REQUIRED,
                assertThrows(ServiceException.class, () -> writer.link(4L, "CUSTOMER", null, true)).getResultCode());
        verifyNoInteractions(relations);
    }

    /** 已关联的主对象保持幂等。 */
    @Test
    void duplicateLinkPreservesPrimaryContext() {
        note.setContextId(8L);
        note.setContextType("CUSTOMER");
        when(relations.selectCount(any())).thenReturn(1L);
        assertFalse(writer.link(4L, "CUSTOMER", 8L, false));
        verify(relations, never()).insert(any(FlashNoteRelation.class));
        verify(notes, never()).update(any(), any());
    }

    /** 删除主对象后回退到下一条关联，审计只写类型。 */
    @Test
    void unlinkSelectsNextContext() {
        note.setContextId(8L);
        note.setContextType("CUSTOMER");
        FlashNoteRelation next = new FlashNoteRelation();
        next.setObjectType("SUPPLIER");
        next.setObjectId(9L);
        next.setObjectName("新供货商");
        when(relations.selectOne(any())).thenReturn(next);
        writer.unrelate(4L, 7L);
        verify(relations).deleteById(7L);
        verify(audit).record(4L, "UNRELATE", "取消关联（客户）");
        assertContext("SUPPLIER", 9L, "新供货商");
    }

    /** 删除最后一条关联后显式清空全部主对象字段。 */
    @Test
    void unlinkLastClearsPrimaryContext() {
        note.setContextId(8L);
        note.setContextType("CUSTOMER");
        writer.unrelate(4L, 7L);
        assertContext(null, null, null);
    }

    /** 切换账号后在锁定父记录之前拒绝两种写入。 */
    @Test
    void switchedAccountCannotChangeLinks() {
        var user = SecurityUserInfo.build(1L, 2L, 9L);
        user.setOriginalUser(SecurityUserInfo.build(1L, 2L, 3L));
        SecurityUtil.setUser(user);
        assertEquals(FlashNoteErrorCode.SWITCHED_ACCOUNT_READONLY,
                assertThrows(ServiceException.class, () -> writer.link(4L, "CUSTOMER", 8L, false)).getResultCode());
        assertEquals(FlashNoteErrorCode.SWITCHED_ACCOUNT_READONLY,
                assertThrows(ServiceException.class, () -> writer.unrelate(4L, 7L)).getResultCode());
        verifyNoInteractions(notes, relations, targets, audit);
    }

    /**
     * 验证主对象三个列各自的实际更新绑定值。
     *
     * @param type 预期业务
     * @param id 预期对象
     * @param name 预期名称
     */
    private void assertContext(String type, Long id, String name) {
        var capture = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(notes).update(isNull(), capture.capture());
        LambdaUpdateWrapper<?> update = capture.getValue();
        assertBound(update, "context_type", type);
        assertBound(update, "context_id", id);
        assertBound(update, "context_name", name);
    }

    /**
     * 按列名读取参数绑定，验证显式置空同样生成 SET 子句。
     *
     * @param update 主对象更新
     * @param column 更新列
     * @param value 预期值
     */
    private void assertBound(LambdaUpdateWrapper<?> update, String column, Object value) {
        var match = Pattern.compile(column + "=#\\{ew.paramNameValuePairs\\.(\\w+)}").matcher(update.getSqlSet());
        assertTrue(match.find(), update.getSqlSet());
        assertTrue(update.getParamNameValuePairs().containsKey(match.group(1)));
        assertEquals(value, update.getParamNameValuePairs().get(match.group(1)));
    }
}
