package com.huake.erp.flashnote.task;

import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteTranscriptMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.service.FlashNoteAuditService;
import com.huake.erp.flashnote.service.FlashNoteStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 录音到期清理：锁云记 → 解除引用 → 标记，同一事务；标记不上整体回滚；提交后才删原文件。
 */
class FlashNoteCleanTaskTest {
    private final FlashNoteMapper mapper = mock(FlashNoteMapper.class);
    private final FlashNoteStorage storage = mock(FlashNoteStorage.class);
    private final FlashNoteAuditService audit = mock(FlashNoteAuditService.class);
    private final TransactionStatus status = mock(TransactionStatus.class);
    private final FlashNoteCleanTask task = new FlashNoteCleanTask();
    private final FlashNote note = new FlashNote();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(task, "flashNoteMapper", mapper);
        ReflectionTestUtils.setField(task, "transcriptMapper", mock(FlashNoteTranscriptMapper.class));
        ReflectionTestUtils.setField(task, "storage", storage);
        ReflectionTestUtils.setField(task, "auditService", audit);
        TransactionTemplate tx = mock(TransactionTemplate.class);
        when(tx.execute(any())).thenAnswer(call -> ((TransactionCallback<?>) call.getArgument(0)).doInTransaction(status));
        ReflectionTestUtils.setField(task, "transactionTemplate", tx);
        note.setNoteId(7L);
        note.setTenantId(1L);
        note.setDeleteFlag(0);
        note.setAudioFileId(9L);
        note.setSourceKey("temp/private/flash-note/1/2/a.mp4");
        when(mapper.selectExpiredAudio()).thenReturn(List.of(note));
        when(mapper.selectExpiredText()).thenReturn(List.of());
    }

    @Test
    void expiredAudioIsReleasedAndMarkedTogether() {
        doAnswer(call -> {
            assertTrue(TenantIgnoreContext.isIgnored(), "后台没有登录身份，按主键解除引用");
            return null;
        }).when(storage).release(7L);
        when(mapper.markAudioCleaned(note)).thenReturn(1);
        task.run();
        var order = inOrder(mapper, storage);
        order.verify(mapper).lockNote(7L);
        order.verify(storage).release(7L);
        order.verify(mapper).markAudioCleaned(note);
        order.verify(storage).delete("temp/private/flash-note/1/2/a.mp4");
        verify(audit).recordSystem(any(), anyString(), anyString());
        assertFalse(TenantIgnoreContext.isIgnored());
    }

    @Test
    void changedNoteRollsBackTheRelease() {
        when(mapper.markAudioCleaned(note)).thenReturn(0);
        task.run();
        verify(status).setRollbackOnly();
        verify(storage, never()).delete(anyString());
        verify(audit, never()).recordSystem(any(), anyString(), anyString());
    }
}
