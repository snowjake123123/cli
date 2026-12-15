package com.huake.erp.crm.service;

import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.TransactionStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 客户导入失败：界面必须能看到失败原因
 *
 * @author kian
 * @since 2026-12-03
 */
@ExtendWith(MockitoExtension.class)
class CrmCustomerImportFailureTest {

    private static final int ERROR_COLUMN = 36;

    @Mock
    private DataSourceTransactionManager transactionManager;
    @Mock
    private ImportProgressService importProgressService;
    @Mock
    private ImportMessageConverter importMessageConverter;
    @Mock
    private ImportProcessExcelWriteUtil excelExportUtil;
    @InjectMocks
    private CrmCustomerImportService service;

    @Test
    void unexpectedErrorShowsGeneralFailure() throws Exception {
        when(importMessageConverter.convertMessage(CommonErrorCode.IMPORT_FAILED, Locale.CHINA)).thenReturn("导入失败!");
        TransactionStatus status = mock(TransactionStatus.class);
        ImportProcess importProcess = new ImportProcess();
        List<ImportValidatorResult> irList = new ArrayList<>(List.of(ImportValidatorResult.normal("检测到 1 条数据")));

        service.importFailed(new DataIntegrityViolationException("Column 'assignment_version' cannot be null"), status,
                importProcess, irList, "公海客户档案导入模板.xlsx", new byte[0], ERROR_COLUMN, new SecurityUserInfo(), Locale.CHINA);

        verify(transactionManager).rollback(status);
        assertSame(irList, importProcess.getImportResultList());
        ImportValidatorResult last = irList.get(irList.size() - 1);
        assertEquals(ImportResultTypeEnum.ERROR.getValue(), last.getState());
        assertEquals("导入失败!", last.getResults().get(0).getMsg());
        assertFalse(importProcess.getIsNeedErrorFile());
        verify(excelExportUtil, never()).writeErrorExcel1(anyInt(), any(), any(), any(), any());
    }

    @Test
    void rowErrorsKeepTheirMessagesAndWriteErrorFile() throws Exception {
        TransactionStatus status = mock(TransactionStatus.class);
        ImportProcess importProcess = new ImportProcess();
        ImportValidatorResult rowError = new ImportValidatorResult(List.of(ImportResult.error("分管人【张三】不存在!")),
                ImportResultTypeEnum.ERROR.getValue());
        rowError.setRowNumber(4);
        List<ImportValidatorResult> irList = new ArrayList<>(List.of(rowError));

        service.importFailed(new IllegalStateException("导入失败，有错误信息，请检查导入数据!"), status,
                importProcess, irList, "公海客户档案导入模板.xlsx", new byte[0], ERROR_COLUMN, new SecurityUserInfo(), Locale.CHINA);

        assertEquals(1, irList.size());
        assertTrue(importProcess.getIsNeedErrorFile());
        verify(importMessageConverter, never()).convertMessage(any(), any());
        verify(excelExportUtil).writeErrorExcel1(eq(ERROR_COLUMN), eq(importProcess), any(), any(), any());
    }
}
