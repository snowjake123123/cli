package com.huake.erp.file.controller;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.api.dto.OssUploadItem;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.msg.FileErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 按路径的通用接口遇到私有文件：原样返回 41036（交给全局异常处理），不改写成读取、上传或删除失败。
 */
class SysFileControllerPrivateTest {
    private final SysFileService service = mock(SysFileService.class);
    private final SysFileController controller = new SysFileController();

    SysFileControllerPrivateTest() {
        ReflectionTestUtils.setField(controller, "sysFileService", service);
    }

    @Test
    void privateRejectionIsKept() {
        ServiceException forbidden = new ServiceException(FileErrorCode.PRIVATE_FILE_FORBIDDEN);
        when(service.batchUploadToOss(any())).thenThrow(forbidden);
        when(service.batchDeleteOssFiles(any())).thenThrow(forbidden);
        when(service.batchGetFileInputStream(any())).thenThrow(forbidden);
        when(service.getFileInputStream(any())).thenThrow(forbidden);
        when(service.getFileAccessUrl(any())).thenThrow(forbidden);
        assertEquals(forbidden, assertThrows(ServiceException.class, () -> controller.batchUploadToOss(List.of(new OssUploadItem()))));
        assertEquals(forbidden, assertThrows(ServiceException.class, () -> controller.batchDeleteOssFiles(List.of("temp/private/a"))));
        assertEquals(forbidden, assertThrows(ServiceException.class, () -> controller.batchGetFileInputStream(List.of("temp/private/a"))));
        assertEquals(forbidden, assertThrows(ServiceException.class, () -> controller.getFileInputStream("temp/private/a")));
        assertEquals(forbidden, assertThrows(ServiceException.class, () -> controller.getFileAccessUrl("temp/private/a")));
    }
}
