package com.huake.erp.common.tools.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.handler.context.SheetWriteHandlerContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;

/**
 * 提示信息追加
 *
 * @author wangkai
 * @since 2023-03-20
 */
@Slf4j
public class CommentWriteHandler implements SheetWriteHandler {

    /**
     * 起始数据行号
     */
    private final Integer dataRowIndex;

    /**
     * 表头起始行号
     */
    private final Integer headRowIndex;

    /**
     * 第几列
     */
    private final Integer colIndex;

    /**
     * 批注内容
     */
    private final String annotation;

    /**
     * 列名
     */
    private final String colName;
    /**
     * 表格样式
     */
    private CellStyle cellStyle;
    private CellStyle cellStyleHeader;

    private static final int COLUMN_WIDTH = 36000;

    private static final short COLOR_INDEX = 10;

    private static final short FONT_HEIGHT_IN_POINTS = 12;

    /**
     * 构造器
     *
     * @param headRowIndex 表头起始行号
     * @param dataRowIndex 数据起始行号
     * @param colIndex     第几列
     * @param annotation   批注内容
     * @param colName      列名
     */
    public CommentWriteHandler(Integer headRowIndex,
                               Integer dataRowIndex,
                               Integer colIndex,
                               String annotation,
                               String colName) {
        this.headRowIndex = headRowIndex == null ? 0 : headRowIndex;
        this.dataRowIndex = dataRowIndex == null ? this.headRowIndex + 1 : dataRowIndex;
        this.colIndex = colIndex;
        this.annotation = annotation;
        this.colName = CharSequenceUtil.isBlank(colName) ? "错误信息" : colName;
    }

    @Override
    public void afterSheetCreate(SheetWriteHandlerContext context) {
        Sheet sheet = context.getWriteSheetHolder().getCachedSheet();
        sheet.setColumnWidth(colIndex, COLUMN_WIDTH);
        Workbook workbook = context.getWriteWorkbookHolder()
                .getCachedWorkbook();
        // 设置列名
        setHeadCell(sheet, workbook);
        // 设置列数据
        setDataCell(sheet, workbook);
    }

    /**
     * 设置列数据
     *
     * @param sheet    标签
     * @param workbook 工作表
     */
    private void setDataCell(Sheet sheet, Workbook workbook) {
        // 内容样式
        setCellStyleValue(workbook);

        Row row = sheet.getRow(dataRowIndex);
        if (row == null) {
            row = sheet.createRow(dataRowIndex);
        }
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            cell = row.createCell(colIndex);
        }
        cell.setCellStyle(cellStyle);
        cell.setCellValue(annotation);
    }

    /**
     * 设置列名
     *
     * @param sheet    标签
     * @param workbook 工作表
     */
    private void setHeadCell(Sheet sheet, Workbook workbook) {
        // 表头样式
        setCellStyleHeader(workbook);

        Row headRow = getHeadRow(sheet);
        Cell headCell = headRow.getCell(colIndex);
        if (headCell == null) {
            headCell = headRow.createCell(colIndex);
        }
        headCell.setCellStyle(cellStyleHeader);
        headCell.setCellValue(colName);
    }

    /**
     * 获取表头行
     *
     * @param sheet 标签
     * @return Row
     */
    private Row getHeadRow(Sheet sheet) {
        Row row = sheet.getRow(headRowIndex);
        if (row == null) {
            row = sheet.createRow(headRowIndex);
        }
        return row;
    }

    /**
     * 设置表头样式
     *
     * @param workbook 表
     */
    private void setCellStyleHeader(Workbook workbook) {
        if (cellStyleHeader != null) {
            return;
        }
        cellStyleHeader = workbook.createCellStyle();
        cellStyleHeader.setAlignment(HorizontalAlignment.CENTER);
        cellStyleHeader.setVerticalAlignment(VerticalAlignment.CENTER);
        cellStyleHeader.setFillForegroundColor(IndexedColors.WHITE.getIndex());
        Font font = workbook.createFont();
        font.setFontName("微软雅黑");
        font.setFontHeightInPoints(FONT_HEIGHT_IN_POINTS);
        cellStyleHeader.setFont(font);
    }

    /**
     * 设置数据样式
     *
     * @param workbook 表
     */
    private void setCellStyleValue(Workbook workbook) {
        if (cellStyle != null) {
            return;
        }
        cellStyle = workbook.createCellStyle();
        cellStyle.setAlignment(HorizontalAlignment.CENTER);
        cellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        cellStyle.setFillForegroundColor(IndexedColors.WHITE.getIndex());
        Font font = workbook.createFont();
        font.setFontName("微软雅黑");
        font.setColor(COLOR_INDEX);
        font.setFontHeightInPoints(FONT_HEIGHT_IN_POINTS);
        cellStyle.setFont(font);
    }
}
