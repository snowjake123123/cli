package com.huake.erp.flashnote.service;

import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.model.system.entity.SysFileRelated;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 录音是否可用：已清理的不算；要有「云记 + 文件 + 业务类型」的有效关联，单条和批量同一判断。
 */
class FlashNoteStorageTest {
    private final SysFileRelatedService related = mock(SysFileRelatedService.class);
    private final FlashNoteStorage storage = new FlashNoteStorage();

    FlashNoteStorageTest() {
        ReflectionTestUtils.setField(storage, "fileRelatedService", related);
    }

    @Test
    void cleanedAudioIsNotAvailable() {
        FlashNote note = note(1L, 9L);
        note.setAudioCleaned(Boolean.TRUE);
        assertNull(storage.audio(note));
        verify(related, never()).getRelatedFile(anyInt(), anyLong(), anyLong());
    }

    @Test
    void batchCheckMatchesNoteAndFile() {
        FlashNote ok = note(1L, 9L);
        FlashNote otherFile = note(2L, 8L);
        FlashNote cleaned = note(3L, 7L);
        cleaned.setAudioCleaned(Boolean.TRUE);
        when(related.getLiveRelations(anyInt(), any())).thenReturn(List.of(relation(1L, 9L), relation(2L, 99L)));
        assertEquals(Set.of(1L), storage.withAudio(List.of(ok, otherFile, cleaned)));
    }

    private static FlashNote note(Long noteId, Long fileId) {
        FlashNote note = new FlashNote();
        note.setNoteId(noteId);
        note.setAudioFileId(fileId);
        note.setAudioCleaned(Boolean.FALSE);
        return note;
    }

    private static SysFileRelated relation(Long objId, Long fileId) {
        SysFileRelated r = new SysFileRelated();
        r.setObjId(objId);
        r.setFileId(fileId);
        return r;
    }
}
