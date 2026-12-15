package com.huake.erp.flashnote.service;

import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import org.junit.jupiter.api.Test;
import javax.annotation.Resource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/** 音频对象只能由提交成功的删除事务清理。 */
class FlashNoteServiceTest {
    @Test
    void storageDeletionRunsOnlyAfterCommit() {
        FlashNoteService service = new FlashNoteService();
        for (var field : FlashNoteService.class.getDeclaredFields()) {
            if (field.isAnnotationPresent(Resource.class)) {
                ReflectionTestUtils.setField(service, field.getName(), mock(field.getType()));
            }
        }
        var permission = (FlashNotePermissionService) ReflectionTestUtils.getField(service, "permissionService");
        var storage = (FlashNoteStorage) ReflectionTestUtils.getField(service, "storage");
        var note = new FlashNote();
        note.setNoteId(1L);
        note.setAudioFileId(9L);
        note.setSourceKey("source");
        when(permission.loadOwned(1L)).thenReturn(note);
        TransactionSynchronizationManager.initSynchronization();
        try {
            service.delete(1L);
            // 先锁云记再读：后台整理刚关联上的录音也会被一并解除
            var mapper = (FlashNoteMapper) ReflectionTestUtils.getField(service, "flashNoteMapper");
            var order = inOrder(mapper, permission, storage);
            order.verify(mapper).lockNote(1L);
            order.verify(permission).loadOwned(1L);
            order.verify(storage).release(1L);
            // 录音在事务内解除引用（对象由文件服务在提交后删），原文件等提交后再删
            verify(storage).release(1L);
            verify(storage, never()).delete("source");
            for (TransactionSynchronization callback : TransactionSynchronizationManager.getSynchronizations()) {
                callback.afterCommit();
            }
            verify(storage).delete("source");
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    /** 原文件已不存在（失败时清掉了 source_key）又没有录音：不再提供重新转写，只能重新上传。 */
    @Test
    void lostSourceCannotBeRetried() {
        var note = new FlashNote();
        note.setStatus("FAILED");
        note.setFailReason("原文件已不存在，请重新上传");
        org.junit.jupiter.api.Assertions.assertNull(FlashNoteService.retryStage(note, false, false));
        note.setSourceKey("temp/private/flash-note/1/2/a.mp4");
        org.junit.jupiter.api.Assertions.assertEquals(FlashNoteStage.EXTRACTING, FlashNoteService.retryStage(note, false, false));
    }
}
