package com.huake.erp.file.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通用文件入口碰不到私有文件：私有业务类型、私有目录下的路径（含不登记的临时文件）、私有读登记，任一命中都拒绝。
 */
class PrivateFileGuardTest {
    private final SysFileMapper mapper = mock(SysFileMapper.class);
    private final PrivateFileGuard guard = new PrivateFileGuard();

    PrivateFileGuardTest() {
        ReflectionTestUtils.setField(guard, "sysFileMapper", mapper);
    }

    @Test
    void privateTypeIsRejected() {
        assertThrows(ServiceException.class, () -> guard.rejectType(FileObjTypeEnum.FLASH_NOTE.getObjType()));
        assertDoesNotThrow(() -> guard.rejectType(FileObjTypeEnum.BANK_QR_CODE.getObjType()));
        assertDoesNotThrow(() -> guard.rejectType(null));
    }

    @Test
    void privateDirectoriesAreRecognisedWithoutRegistration() {
        assertTrue(PrivateFileGuard.isPrivatePath("temp/private/flash-note/1/2/a.wav"));
        assertTrue(PrivateFileGuard.isPrivatePath("1/2/FLASH_NOTE/abc_9.mp3"));
        assertTrue(PrivateFileGuard.isPrivatePath("flash-note/202611/old.mp3"), "云记退役目录在清完前也受保护");
        assertTrue(PrivateFileGuard.isPrivatePath("https://oss-dev.jiufire.com/temp/private/flash-note/1/2/a.wav"), "历史完整地址先还原成 key");
        assertTrue(PrivateFileGuard.isPrivatePath("https://oss-dev.jiufire.com/flash-note/202611/old.mp3"));
        assertFalse(PrivateFileGuard.isPrivatePath("https://oss-dev.jiufire.com/1/2/EXPENSE_APPLY/abc.pdf"));
        assertFalse(PrivateFileGuard.isPrivatePath("temp/preview/abc/a.pdf"));
        assertFalse(PrivateFileGuard.isPrivatePath("1/2/EXPENSE_APPLY/abc.pdf"));
        assertThrows(ServiceException.class, () -> guard.rejectPaths(List.of("temp/private/flash-note/1/2/a.wav")));
        verify(mapper, never()).countPrivate(any(), any(), any(), any());
    }

    @SuppressWarnings("unchecked")
    @Test
    void idLookupsAlsoCheckThePhysicalPath() {
        when(mapper.countPrivate(any(), any(), any(), any())).thenReturn(1);
        assertThrows(ServiceException.class, () -> guard.rejectFiles(List.of(1L)));
        assertThrows(ServiceException.class, () -> guard.rejectRelated(List.of(2L)));
        SysFileRelated add = new SysFileRelated();
        add.setFileId(1L);
        assertThrows(ServiceException.class, () -> guard.rejectRelations(List.of(add)));
        ArgumentCaptor<Collection<String>> patterns = ArgumentCaptor.forClass(Collection.class);
        verify(mapper, atLeastOnce()).countPrivate(any(), any(), any(), patterns.capture());
        assertTrue(patterns.getValue().contains("temp/private/%"));
        // 下划线转义，按字面匹配目录名
        assertTrue(patterns.getValue().contains("%/FLASH\\_NOTE/%"));
    }

    /** 查询漏取 private_read 时，私有目录下的文件也不给永久地址。 */
    @Test
    void privateDirFileHasNoPermanentUrl() {
        SysFile file = new SysFile();
        file.setFileSourceType("OSS");
        file.setFileStoragePath("1/2/FLASH_NOTE/abc_9.mp3");
        assertNull(file.getFilePath());
    }

    @Test
    void publicOrEmptyPasses() {
        when(mapper.countPrivate(any(), any(), any(), any())).thenReturn(0);
        assertDoesNotThrow(() -> guard.rejectFiles(List.of(1L)));
        assertDoesNotThrow(() -> guard.rejectPaths(List.of("1/2/EXPENSE_APPLY/abc.pdf")));
        assertDoesNotThrow(() -> guard.rejectPaths(List.of()));
    }
}
