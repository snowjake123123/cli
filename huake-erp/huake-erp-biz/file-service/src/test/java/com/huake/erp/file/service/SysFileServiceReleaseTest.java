package com.huake.erp.file.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.vo.resp.SysObjFileRelVo;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

/**
 * 释放文件：最后一个引用解除后，提交时删对象；还有引用不删；公共记录指向私有路径只删记录不删对象。
 */
class SysFileServiceReleaseTest {
    private final SysFileMapper mapper = mock(SysFileMapper.class);
    private final SysFileRelatedService related = mock(SysFileRelatedService.class);
    private final SysFileService service = new SysFileService();
    private MockedStatic<OssUtil> oss;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), SysFile.class);
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "sysFileMapper", mapper);
        ReflectionTestUtils.setField(service, "fileRelatedService", related);
        oss = mockStatic(OssUtil.class);
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
        oss.close();
    }

    @Test
    void lastReferenceDeletesPrivateRecordingAfterCommit() {
        release(file(9L, "1/2/FLASH_NOTE/abc_9.mp3", 1), Set.of());
        oss.verify(() -> OssUtil.deleteObjects(any()), never());
        commit();
        oss.verify(() -> OssUtil.deleteObjects(List.of("1/2/FLASH_NOTE/abc_9.mp3")));
    }

    @Test
    void stillReferencedFileIsKept() {
        release(file(9L, "1/2/FLASH_NOTE/abc_9.mp3", 1), Set.of(9L));
        commit();
        oss.verify(() -> OssUtil.deleteObjects(any()), never());
    }

    @Test
    void publicRecordNeverDeletesPrivateObject() {
        release(file(8L, "temp/private/flash-note/1/2/a.mp4", 0), Set.of());
        commit();
        oss.verify(() -> OssUtil.deleteObjects(List.of("temp/private/flash-note/1/2/a.mp4")), never());
    }

    /** 批量取流遇到私有文件整批拒绝（41036），不能被并行读取吞掉、当成读到空文件。 */
    @Test
    void batchStreamRejectsPrivateFiles() {
        PrivateFileGuard guard = new PrivateFileGuard();
        ReflectionTestUtils.setField(guard, "sysFileMapper", mapper);
        ReflectionTestUtils.setField(service, "privateFileGuard", guard);
        try (MockedStatic<FileUploadUtils> utils = mockStatic(FileUploadUtils.class)) {
            utils.when(FileUploadUtils::loadExternalNet).thenReturn("https://oss-dev.jiufire.com");
            ServiceException e = assertThrows(ServiceException.class, () -> service.batchGetFileInputStream(
                    List.of("1/2/EXPENSE_APPLY/a.pdf", "https://oss-dev.jiufire.com/1/2/FLASH_NOTE/abc_9.mp3")));
            assertEquals(FileErrorCode.PRIVATE_FILE_FORBIDDEN, e.getResultCode());
        }
    }

    /** 地址解码不了的单项按单项失败处理，不拖垮同批其他文件。 */
    @Test
    void undecodableAddressFailsOnlyItself() {
        PrivateFileGuard guard = new PrivateFileGuard();
        ReflectionTestUtils.setField(guard, "sysFileMapper", mapper);
        ReflectionTestUtils.setField(service, "privateFileGuard", guard);
        // 静态方法的模拟只对当前线程生效：任务在当前线程执行
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor() {
            @Override
            public void execute(Runnable task) {
                task.run();
            }
        };
        ReflectionTestUtils.setField(service, "fileUploadExecutor", executor);
        try (MockedStatic<FileUploadUtils> utils = mockStatic(FileUploadUtils.class)) {
            utils.when(FileUploadUtils::loadExternalNet).thenReturn("https://oss-dev.jiufire.com");
            utils.when(() -> FileUploadUtils.loadInputSteamByFilePath("1/2/EXPENSE_APPLY/a.pdf"))
                    .thenAnswer(call -> new java.io.ByteArrayInputStream(new byte[]{1, 2}));
            var result = service.batchGetFileInputStream(List.of("1/2/EXPENSE_APPLY/a.pdf", "https://oss-dev.jiufire.com/discount-50%.pdf"));
            assertEquals(2, result.get("1/2/EXPENSE_APPLY/a.pdf").length);
            assertEquals(0, result.get("https://oss-dev.jiufire.com/discount-50%.pdf").length);
        }
    }

    private void release(SysObjFileRelVo file, Set<Long> stillReferenced) {
        SysObjFileVo vo = new SysObjFileVo();
        vo.setObjId(5L);
        vo.setFiles(List.of(file));
        when(related.getFileRelatedByObjIds(List.of(5L), 225)).thenReturn(List.of(vo));
        when(related.getFileIdsWithRelated(any())).thenReturn(stillReferenced);
        when(mapper.selectLivePaths(any())).thenReturn(List.of());
        service.batchDeleteFilesByObjIdsAndType(List.of(5L), 225);
    }

    private static void commit() {
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
    }

    private static SysObjFileRelVo file(Long id, String key, int privateRead) {
        SysObjFileRelVo file = new SysObjFileRelVo();
        file.setFileId(id);
        file.setFileStoragePath(key);
        file.setFileSourceType("OSS");
        file.setPrivateRead(privateRead);
        return file;
    }
}
