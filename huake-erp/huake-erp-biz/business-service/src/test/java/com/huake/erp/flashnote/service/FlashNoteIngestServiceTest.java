package com.huake.erp.flashnote.service;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ContentTypeUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteConfig;
import com.huake.erp.flashnote.service.media.FlashNoteMediaService;
import com.huake.erp.flashnote.service.pipeline.FlashNotePipeline;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationService;
import com.huake.erp.flashnote.vo.req.FlashNoteImportReq;
import com.huake.erp.flashnote.vo.req.FlashNoteUploadReq;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** APP 分段缺失须在上传前拒绝。 */
class FlashNoteIngestServiceTest {
    /** 转写服务直接支持、不用转码的格式 */
    private static final List<String> DIRECT_ASR_EXTS = List.of("wav", "mp3", "m4a", "aac", "ogg", "amr");
    /** 要先转码才能转写的格式 */
    private static final List<String> TRANSCODE_EXTS = List.of("webm", "wma", "flac", "opus", "mp4");
    /** 按 audio/扩展名 存类型的格式 */
    private static final List<String> SAME_NAME_AUDIO_EXTS = List.of("wav", "ogg", "amr", "aac");

    @AfterEach
    void clear() {
        SecurityUtil.clearUser();
    }

    @Test
    void concurrentDirectSubmitReturnsSubmittingBeforeReadingStorage() {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var service = new FlashNoteIngestService();
        var redisson = mock(RedissonClient.class);
        when(redisson.getLock(anyString())).thenReturn(mock(RLock.class));
        ReflectionTestUtils.setField(service, "redisson", redisson);
        var req = new FlashNoteImportReq();
        req.setObjectKey("client.wav");
        try (var redis = mockStatic(RedisUtil.class)) {
            assertEquals(FlashNoteErrorCode.SUBMITTING, assertThrows(ServiceException.class, () -> service.submit(req)).getResultCode());
        }
    }

    /** 直传提交只复制出客户端写不到的快照作为原文件，转码和登记由后台做；客户端对象随即删除。 */
    @Test
    void directSubmitKeepsPrivateSnapshotAsSource() throws Exception {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var service = new FlashNoteIngestService();
        var redisson = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(redisson.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock()).thenReturn(true);
        ReflectionTestUtils.setField(service, "redisson", redisson);
        var permission = mock(FlashNotePermissionService.class);
        when(permission.currentUserId()).thenReturn(3L);
        ReflectionTestUtils.setField(service, "permissionService", permission);
        var audit = mock(FlashNoteAuditService.class);
        when(audit.completedUpload(anyString())).thenReturn(null);
        when(audit.lockAndFindUpload(anyString())).thenReturn(null);
        ReflectionTestUtils.setField(service, "auditService", audit);
        configureCreation(service);
        var notes = mock(FlashNoteMapper.class);
        when(notes.insert(any(FlashNote.class))).thenAnswer(call -> {
            FlashNote note = call.getArgument(0);
            note.setNoteId(42L);
            assertNull(note.getAudioFileId());
            assertEquals("temp/private/flash-note/1/2/snap.wav", note.getSourceKey());
            assertEquals(FlashNoteStage.EXTRACTING.name(), note.getStatus());
            assertEquals(32, note.getDurationSec());
            return 1;
        });
        ReflectionTestUtils.setField(service, "flashNoteMapper", notes);
        ReflectionTestUtils.setField(service, "pipeline", mock(FlashNotePipeline.class));
        ReflectionTestUtils.setField(service, "mediaService", mock(FlashNoteMediaService.class));
        var storage = mock(FlashNoteStorage.class);
        when(storage.size("client.wav")).thenReturn(1048576L);
        when(storage.head(anyString(), anyInt())).thenReturn("RIFF".getBytes());
        when(storage.newTempKey("wav")).thenReturn("temp/private/flash-note/1/2/snap.wav");
        ReflectionTestUtils.setField(service, "storage", storage);
        var req = new FlashNoteImportReq();
        req.setObjectKey("client.wav");
        req.setDurationSec(32);
        try (var redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strGet("flash-note:upload-ticket:1:2:3:client.wav")).thenReturn("3:RECORD");
            assertEquals(42L, service.submit(req));
            verify(storage).copyPrivate("client.wav", "temp/private/flash-note/1/2/snap.wav", 1048576L);
            verify(storage).delete("client.wav");
            verify(storage, never()).delete("temp/private/flash-note/1/2/snap.wav");
            verify(storage, never()).relate(any(), any());
        }
    }

    /** 转写服务不收的音频（如 webm）和视频一样记成原文件，后台先转成 mp3 再转写。 */
    @Test
    void importedWebmIsTranscodedBeforeTranscribing() throws Exception {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var service = new FlashNoteIngestService();
        var redisson = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(redisson.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock()).thenReturn(true);
        ReflectionTestUtils.setField(service, "redisson", redisson);
        var permission = mock(FlashNotePermissionService.class);
        when(permission.currentUserId()).thenReturn(3L);
        ReflectionTestUtils.setField(service, "permissionService", permission);
        var audit = mock(FlashNoteAuditService.class);
        when(audit.completedUpload(anyString())).thenReturn(null);
        when(audit.lockAndFindUpload(anyString())).thenReturn(null);
        ReflectionTestUtils.setField(service, "auditService", audit);
        configureCreation(service);
        var notes = mock(FlashNoteMapper.class);
        when(notes.insert(any(FlashNote.class))).thenAnswer(call -> {
            FlashNote note = call.getArgument(0);
            note.setNoteId(42L);
            assertNull(note.getAudioFileId());
            assertEquals("private.webm", note.getSourceKey());
            assertEquals(FlashNoteStage.EXTRACTING.name(), note.getStatus());
            return 1;
        });
        ReflectionTestUtils.setField(service, "flashNoteMapper", notes);
        ReflectionTestUtils.setField(service, "pipeline", mock(FlashNotePipeline.class));
        var media = mock(FlashNoteMediaService.class);
        ReflectionTestUtils.setField(service, "mediaService", media);
        var storage = mock(FlashNoteStorage.class);
        when(storage.size("client.webm")).thenReturn(4096L);
        when(storage.head(anyString(), anyInt())).thenReturn(new byte[]{0x1A, 0x45, (byte) 0xDF, (byte) 0xA3});
        when(storage.newTempKey("webm")).thenReturn("private.webm");
        ReflectionTestUtils.setField(service, "storage", storage);
        var req = new FlashNoteImportReq();
        req.setObjectKey("client.webm");
        try (var redis = mockStatic(RedisUtil.class)) {
            redis.when(() -> RedisUtil.strGet("flash-note:upload-ticket:1:2:3:client.webm")).thenReturn("3:IMPORT");
            assertEquals(42L, service.submit(req));
            verify(storage, never()).delete("private.webm");
        }
    }

    @Test
    void onlyFormatsTheAsrAcceptsSkipTranscoding() {
        for (String ext : DIRECT_ASR_EXTS) {
            assertFalse(FlashNoteAudioFormat.needsExtract(ext, 1024), ext);
        }
        for (String ext : TRANSCODE_EXTS) {
            assertTrue(FlashNoteAudioFormat.needsExtract(ext, 1024), ext);
        }
        assertTrue(FlashNoteAudioFormat.needsExtract("wav", FlashNoteAudioFormat.MAX_ASR_DIRECT + 1), "超过直送上限的也转码");
        assertTrue(FlashNoteAudioFormat.needsConvert("wav", 1024), "wav 存成正式录音前转 mp3 省空间");
        assertFalse(FlashNoteAudioFormat.needsConvert("mp3", 1024));
        assertEquals(FlashNoteErrorCode.FILE_FORMAT_UNSUPPORTED, assertThrows(ServiceException.class,
                () -> FlashNoteAudioFormat.requireAudio("chunk.webm", 10, 100, FlashNoteAudioFormat.ASR_EXTS)).getResultCode());
    }

    /** 回收站目标不阻断录音入库和后续处理。 */
    @Test
    void keepsRecordingWhenTargetIsInaccessible() throws Exception {
        assertRecordingKept(FlashNoteErrorCode.RELATION_TARGET_NOT_ACCESSIBLE);
    }

    /** 录音期间失去业务菜单权限也保留待归档云记。 */
    @Test
    void keepsRecordingWhenTargetPermissionIsLost() throws Exception {
        assertRecordingKept(FlashNoteErrorCode.NO_PERMISSION);
    }

    /** 通过 APP 上传入口验证主记录、正式录音登记关联和流水线投递。 */
    private void assertRecordingKept(IResultCode code) throws Exception {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var service = new FlashNoteIngestService();
        configureCreation(service);
        var storage = mock(FlashNoteStorage.class);
        SysFile file = new SysFile();
        file.setFileId(99L);
        when(storage.store(any(Path.class), anyString())).thenReturn(file);
        ReflectionTestUtils.setField(service, "storage", storage);
        var notes = mock(FlashNoteMapper.class);
        when(notes.insert(any(FlashNote.class))).thenAnswer(call -> {
            FlashNote note = call.getArgument(0);
            note.setNoteId(42L);
            assertNull(note.getContextType());
            assertNull(note.getContextId());
            assertNull(note.getContextName());
            assertEquals(99L, note.getAudioFileId());
            assertEquals(FlashNoteStage.SUBMITTING.name(), note.getStatus());
            return 1;
        });
        ReflectionTestUtils.setField(service, "flashNoteMapper", notes);
        var targets = mock(FlashNoteRelationService.class);
        when(targets.resolveForLink("CUSTOMER", 8L)).thenThrow(new ServiceException(code));
        var writer = new FlashNoteRelationWriter();
        ReflectionTestUtils.setField(writer, "permissionService", mock(FlashNotePermissionService.class));
        ReflectionTestUtils.setField(writer, "relationService", targets);
        ReflectionTestUtils.setField(service, "relationWriter", writer);
        ReflectionTestUtils.setField(service, "auditService", mock(FlashNoteAuditService.class));
        var pipeline = mock(FlashNotePipeline.class);
        ReflectionTestUtils.setField(service, "pipeline", pipeline);
        var req = new FlashNoteUploadReq();
        req.setContextType("CUSTOMER");
        req.setContextId(8L);
        req.setDurationSec(5);
        var part = new MockMultipartFile("file", "record.mp3", "audio/mpeg", new byte[]{1});
        assertEquals(42L, service.upload(List.of(part), req));
        verify(targets).resolveForLink("CUSTOMER", 8L);
        verify(storage).requireCapacity();
        verify(storage).relate(file, 42L);
        verify(pipeline).kick(42L);
    }

    /** 配置建单所需的保留期限并在本地执行事务回调。 */
    private void configureCreation(FlashNoteIngestService service) {
        var configs = mock(FlashNoteConfigService.class);
        FlashNoteConfig config = new FlashNoteConfig();
        config.setAudioMonths(1);
        config.setTranscriptMonths(2);
        when(configs.getOrCreate()).thenReturn(config);
        ReflectionTestUtils.setField(service, "configService", configs);
        var tx = mock(TransactionTemplate.class);
        when(tx.execute(any())).thenAnswer(call -> ((TransactionCallback<?>) call.getArgument(0)).doInTransaction(null));
        ReflectionTestUtils.setField(service, "transactionTemplate", tx);
    }

    /** 正式录音可能保留的格式都按浏览器播放器认的类型存。 */
    @Test
    void audioTypesMatchPlaybackFormats() {
        assertEquals("audio/mp4", ContentTypeUtils.getContentType("a.m4a"));
        assertEquals("audio/mpeg", ContentTypeUtils.getContentType("a.mp3"));
        for (String ext : SAME_NAME_AUDIO_EXTS) {
            assertEquals("audio/" + ext, ContentTypeUtils.getContentType("a." + ext));
        }
    }

    @Test
    void rejectsMissingPartBeforeStorage() {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        FlashNoteUploadReq req = new FlashNoteUploadReq();
        req.setPartCount(2);
        var part = new MockMultipartFile("file", "a.mp3", "audio/mpeg", new byte[]{1});
        assertThrows(ServiceException.class, () -> new FlashNoteIngestService().upload(List.of(part), req));
        assertEquals(121, FlashNoteAudioFormat.estimatedSeconds(1440001L, 12000));
    }
}
