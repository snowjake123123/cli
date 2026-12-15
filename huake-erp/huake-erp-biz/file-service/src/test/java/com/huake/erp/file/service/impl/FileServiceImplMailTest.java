package com.huake.erp.file.service.impl;

import cn.hutool.core.lang.Tuple;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.file.service.PrivateFileGuard;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FileErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/**
 * 邮件附件的对象名是 {租户}/{组织}/{业务目录}/{md5}.{扩展名}：写 OSS 之前就拒绝私有类型、未知类型和不是 MD5 的摘要。
 */
class FileServiceImplMailTest {
    private final FileServiceImpl service = new FileServiceImpl();

    FileServiceImplMailTest() {
        PrivateFileGuard guard = new PrivateFileGuard();
        ReflectionTestUtils.setField(guard, "sysFileMapper", mock(SysFileMapper.class));
        ReflectionTestUtils.setField(service, "privateFileGuard", guard);
    }

    @Test
    void rejectsBeforeAnyWrite() {
        Integer mail = FileObjTypeEnum.BANK_QR_CODE.getObjType();
        List<Tuple> crafted = List.of(new Tuple(null, 1L, null, null, "FLASH_NOTE/abc_9"));
        assertEquals(FileErrorCode.FILE_CODE_INVALID,
                assertThrows(ServiceException.class, () -> service.uploadMailInputStream(crafted, mail, 1L, 2L, 3L)).getResultCode());
        List<Tuple> ok = List.of(new Tuple(null, 1L, null, null, "0123456789abcdef0123456789abcdef"));
        assertEquals(FileErrorCode.PRIVATE_FILE_FORBIDDEN, assertThrows(ServiceException.class,
                () -> service.uploadMailInputStream(ok, FileObjTypeEnum.FLASH_NOTE.getObjType(), 1L, 2L, 3L)).getResultCode());
        assertEquals(FileErrorCode.PLEASE_SPECIFY_BUSINESS_TYPE,
                assertThrows(ServiceException.class, () -> service.uploadMailInputStream(ok, 999999, 1L, 2L, 3L)).getResultCode());
    }
}
