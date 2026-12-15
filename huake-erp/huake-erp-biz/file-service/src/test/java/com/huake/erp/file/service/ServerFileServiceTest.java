package com.huake.erp.file.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.security.model.SecurityUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 服务端文件入库：访问级别由业务类型决定，先登记后上传，私有读对象 key 带文件 id，关联前确认文件仍有效。
 */
class ServerFileServiceTest {
    private static final Integer FLASH_NOTE = FileObjTypeEnum.FLASH_NOTE.getObjType();
    private final SysFileMapper mapper = mock(SysFileMapper.class);
    private final SysFileService sysFileService = mock(SysFileService.class);
    private final SysFileRelatedService relatedService = mock(SysFileRelatedService.class);
    private final ServerFileService service = new ServerFileService();
    private final RLock lock = mock(RLock.class);
    private final RedissonClient redisson = mock(RedissonClient.class);
    private Path local;

    @BeforeEach
    void setUp() throws Exception {
        when(redisson.getLock(anyString())).thenReturn(lock);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        ReflectionTestUtils.setField(service, "redissonClient", redisson);
        FileConfig.FILE_TYPE = "OSS";
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        ReflectionTestUtils.setField(service, "sysFileMapper", mapper);
        ReflectionTestUtils.setField(service, "sysFileService", sysFileService);
        ReflectionTestUtils.setField(service, "fileRelatedService", relatedService);
        local = Files.createTempFile("server-file-", ".mp3");
        Files.write(local, new byte[]{1, 2, 3});
    }

    @AfterEach
    void tearDown() throws Exception {
        SecurityUtil.clearUser();
        Files.deleteIfExists(local);
    }

    @Test
    void newPrivateFileIsRegisteredBeforeUploadUnderItsOwnKey() throws Exception {
        try (MockedStatic<OssUtil> oss = mockStatic(OssUtil.class)) {
            // 上传时记录必须已经登记
            oss.when(() -> OssUtil.uploadPrivate(any(), anyString(), anyString())).thenAnswer(call -> {
                verify(mapper).insert(any(SysFile.class));
                return null;
            });
            SysFile file = service.store(local, "周会.mp3", FLASH_NOTE);
            assertEquals(1, file.getPrivateRead());
            assertEquals(3L, file.getFileBytes());
            assertTrue(file.getFileStoragePath().startsWith("1/2/FLASH_NOTE/" + file.getMd5Code() + "_" + file.getFileId() + "."));
            assertNull(file.getFilePath(), "私有读文件没有永久地址");
            // 同内容入库按 MD5 串行，用完释放
            verify(redisson).getLock(startsWith("file:server-store:1:"));
            verify(lock).lock();
            verify(lock).unlock();
            oss.verify(() -> OssUtil.uploadPrivate(any(), anyString(), anyString()));
        }
    }

    /** 上传结果不明（可能已写成）时保留登记：不撤掉别人可能已复用的记录，没关联的由孤儿清理回收。 */
    @Test
    void failedUploadKeepsTheRegistration() {
        try (MockedStatic<OssUtil> oss = mockStatic(OssUtil.class)) {
            oss.when(() -> OssUtil.uploadPrivate(any(), anyString(), anyString())).thenThrow(new IllegalStateException("oss timeout"));
            assertThrows(IllegalStateException.class, () -> service.store(local, "周会.mp3", FLASH_NOTE));
            verify(mapper).insert(any(SysFile.class));
            verify(mapper, never()).deleteById(any(Long.class));
        }
    }

    @Test
    void sameContentReusesLiveFileOfSameAccessLevel() throws Exception {
        SysFile existing = new SysFile();
        existing.setFileId(77L);
        existing.setFileSourceType("OSS");
        existing.setFileStoragePath("1/2/FLASH_NOTE/x_77.mp3");
        when(mapper.getByMd5Code(any(), anyInt())).thenReturn(List.of(existing));
        try (MockedStatic<OssUtil> oss = mockStatic(OssUtil.class)) {
            oss.when(() -> OssUtil.exist("1/2/FLASH_NOTE/x_77.mp3")).thenReturn(true);
            // ACL 不是私有的不复用
            oss.when(() -> OssUtil.isPrivate("1/2/FLASH_NOTE/x_77.mp3")).thenReturn(false);
            org.junit.jupiter.api.Assertions.assertNotEquals(77L, service.store(local, "周会.mp3", FLASH_NOTE).getFileId());
            oss.when(() -> OssUtil.isPrivate("1/2/FLASH_NOTE/x_77.mp3")).thenReturn(true);
            org.mockito.Mockito.clearInvocations(mapper);
            oss.clearInvocations();
            assertEquals(77L, service.store(local, "周会.mp3", FLASH_NOTE).getFileId());
            verify(mapper).getByMd5Code(any(), eq(1));
            verify(mapper, never()).insert(any(SysFile.class));
            oss.verify(() -> OssUtil.uploadPrivate(any(), anyString(), anyString()), never());
        }
    }

    @Test
    void relateRequiresTheFileToBeStillLive() {
        SysFile file = new SysFile();
        file.setFileId(9L);
        file.setFileBytes(3L);
        when(mapper.lockLiveFiles(List.of(9L))).thenReturn(List.of());
        assertEquals(FileErrorCode.FILE_NOT_EXIST,
                assertThrows(ServiceException.class, () -> service.relate(file, FLASH_NOTE, 5L)).getResultCode());
        verify(relatedService, never()).save(any());

        when(mapper.lockLiveFiles(List.of(9L))).thenReturn(List.of(9L));
        service.relate(file, FLASH_NOTE, 5L);
        ArgumentCaptor<SysFileRelated> saved = ArgumentCaptor.forClass(SysFileRelated.class);
        verify(relatedService).save(saved.capture());
        assertEquals(3L, saved.getValue().getFileBytes());
        assertEquals(1L, saved.getValue().getTenantId());
        assertEquals(2L, saved.getValue().getOrgId());
    }
}
