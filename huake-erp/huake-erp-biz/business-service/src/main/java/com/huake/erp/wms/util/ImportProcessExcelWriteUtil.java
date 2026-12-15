package com.huake.erp.wms.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.SysFile;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ImportProcessExcelWriteUtil {
    @Resource
    private SysFileService sysFileService;
    private static final String ERROR_MESSAGE = "ImportProcessExcelWriteUtil.ERROR_MESSAGE";
    @Resource
    private I18nConverter i18nConverter;

    public static ByteArrayOutputStream getBos(InputStream in) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try {
            BufferedInputStream br = new BufferedInputStream(in);
            for (int c; (c = br.read()) != -1; ) {
                bos.write(c);
            }
            br.close();
        } catch (Exception e) {
            log.error("", e);
        }
        return bos;
    }

    @Transactional(rollbackFor = Exception.class)
    public void writeErrorExcel1(int colIndex, ImportProcess importProcess, byte[] bytes, Long tenantId, Long orgId) throws IOException {
        List<ImportValidatorResult> errorMessageList = importProcess.getImportResultList().stream().filter(i ->
                i.getState() == ImportResultTypeEnum.ERROR.getValue()
                        && Objects.nonNull(i.getRowNumber())
                        && ImportResult.containErrorResult(i.getResults())).toList();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
        //处理excel数据(单号_年月日时分秒)
        String errorExcelFileName = importProcess.getErrorExcelFileName();
        String fileName = errorExcelFileName.substring(0, errorExcelFileName.lastIndexOf("."))
                + "_" + DateUtil.format(new Date(), DatePattern.PURE_DATETIME_MS_PATTERN) + ".xlsx";
        Map<Integer, String> messageMap = errorMessageList.stream()
                .collect(Collectors.toMap(i -> i.getRowNumber() - 1,
                        r -> CollUtil.join(r.getResults().stream()
                                .filter(i -> i.getType() == ImportResultTypeEnum.ERROR.getValue()).map(ImportResult::getMsg).toList(), "\n")));
        //创建excel
        XSSFWorkbook workbook = new XSSFWorkbook(bis);
        XSSFSheet sheetAt = workbook.getSheetAt(0);
        XSSFCell headCell = sheetAt.getRow(importProcess.getHeadRowIndex()).getCell(colIndex - 1);
        XSSFCell contentCell = sheetAt.getRow(importProcess.getHeadRowIndex() + 1).getCell(0);
        sheetAt.setColumnWidth(colIndex, 100 * 256);
        XSSFCellStyle cellStyle = workbook.createCellStyle();
        if (Objects.nonNull(contentCell)) {
            cellStyle.cloneStyleFrom(contentCell.getCellStyle());
        }
        Font font = workbook.createFont();
        font.setColor(IndexedColors.RED.getIndex());
        cellStyle.setFont(font);
        // 设置文字左对齐
        cellStyle.setAlignment(HorizontalAlignment.LEFT);
        // 启用自动换行
        cellStyle.setWrapText(true);
        String errorMessage = i18nConverter.convertConstant(ERROR_MESSAGE, UserLocaleContextHolder.getLocale());

        // 在表头设置错误信息标题
        XSSFCell headerCell = sheetAt.getRow(importProcess.getHeadRowIndex()).getCell(colIndex);
        if (Objects.isNull(headerCell)) {
            headerCell = sheetAt.getRow(importProcess.getHeadRowIndex()).createCell(colIndex);
        }
        headerCell.setCellValue(errorMessage);
        if (Objects.nonNull(headCell) && Objects.nonNull(headCell.getCellStyle())) {
            headerCell.setCellStyle(headCell.getCellStyle());
        }

        // 遍历工作表的所有行，只在有错误信息的行填充错误信息，其他行保持空白
        int lastRowNum = sheetAt.getLastRowNum();
        for (int rowNum = importProcess.getHeadRowIndex() + 1; rowNum <= lastRowNum; rowNum++) {
            XSSFRow row = sheetAt.getRow(rowNum);
            if (Objects.isNull(row)) {
                continue; // 跳过不存在的行
            }

            XSSFCell cell = row.getCell(colIndex);
            if (Objects.isNull(cell)) {
                cell = row.createCell(colIndex);
            }

            // 如果当前行有错误信息，则设置错误信息，否则将单元格设为空白
            if (messageMap.containsKey(rowNum)) {
                cell.setCellValue(messageMap.get(rowNum));
                cell.setCellStyle(cellStyle);  // 使用错误样式
                // 计算换行次数以确定合适的行高
                int lineCount = messageMap.get(rowNum).length() - messageMap.get(rowNum).replace("\n", "").length() + 1;
                // 最小高度为基础高度的3倍，每增加一行就增加一个基础行的高度
                short newHeight = (short) (row.getHeight() * Math.max(3, lineCount * 1.5));
                row.setHeight(newHeight);
            } else {
                cell.setCellValue("");  // 其他行设为空白
                // 使用内容单元格样式，如果没有则使用默认样式
                if (Objects.nonNull(contentCell)) {
                    cell.setCellStyle(contentCell.getCellStyle());
                }
            }
        }
        workbook.write(bos);
        importProcess.setProgress(65.0);
        MultipartFile fileData = new MockMultipartFile("file", fileName,
                MediaType.MULTIPART_FORM_DATA_VALUE, bos.toByteArray());
        // 上传并记录失败文件
        List<SysFile> files = FileUploadUtils.upload(new MultipartFile[]{fileData},
                FileObjTypeEnum.IMPORT_ERROR_LOG.getObjType(), CollUtil.newArrayList(), tenantId, orgId);
        sysFileService.saveImportFile(files);
        importProcess.setProgress(70.0);

        if (CollUtil.isNotEmpty(files)) {
            importProcess.setErrorExcelFileName(fileName);
            importProcess.setUrl(files.get(0).getFilePath());
        }
    }

}
