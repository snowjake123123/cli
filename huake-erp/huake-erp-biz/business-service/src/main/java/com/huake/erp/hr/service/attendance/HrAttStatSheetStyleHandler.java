package com.huake.erp.hr.service.attendance;

import com.alibaba.excel.write.handler.CellWriteHandler;
import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.handler.context.CellWriteHandlerContext;
import com.alibaba.excel.write.handler.context.SheetWriteHandlerContext;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 考勤统计导出标题、冻结行和小数列格式。
 *
 * @author sunxk
 * @since 2026-10-13
 */
public class HrAttStatSheetStyleHandler implements SheetWriteHandler, CellWriteHandler {

    private final String title;
    private final int columnCount;
    private final Set<Integer> decimalColumns;
    private final Map<Short, CellStyle> decimalStyles = new HashMap<>();

    public HrAttStatSheetStyleHandler(String title, int columnCount, Integer... decimalColumns) {
        this.title = title;
        this.columnCount = columnCount;
        this.decimalColumns = Set.of(decimalColumns);
    }

    /**
     * 在通用样式写入完成后设置小数格式，避免被后续样式覆盖。
     */
    @Override
    public int order() {
        return Integer.MAX_VALUE;
    }

    /**
     * 时长与比率数值统一两位小数，并按原样式缓存，避免逐单元格新增样式。
     */
    @Override
    public void afterCellDispose(CellWriteHandlerContext context) {
        Cell cell = context.getCell();
        if (Boolean.TRUE.equals(context.getHead()) || cell == null || cell.getRowIndex() < 2
                || !decimalColumns.contains(cell.getColumnIndex()) || cell.getCellType() != CellType.NUMERIC) {
            return;
        }
        cell.setCellValue(BigDecimal.valueOf(cell.getNumericCellValue()).setScale(2, RoundingMode.HALF_UP).doubleValue());
        CellStyle style = decimalStyles.computeIfAbsent(cell.getCellStyle().getIndex(), key -> {
            Workbook workbook = context.getWriteWorkbookHolder().getWorkbook();
            CellStyle decimalStyle = workbook.createCellStyle();
            decimalStyle.cloneStyleFrom(cell.getCellStyle());
            decimalStyle.setDataFormat(workbook.createDataFormat().getFormat("0.00"));
            return decimalStyle;
        });
        cell.setCellStyle(style);
    }

    /**
     * 在表头上方创建标题，并固定标题及表头两行。
     */
    @Override
    public void afterSheetCreate(SheetWriteHandlerContext context) {
        Sheet sheet = context.getWriteSheetHolder().getSheet();
        Workbook workbook = context.getWriteWorkbookHolder().getWorkbook();
        Row titleRow = sheet.createRow(0);
        titleRow.setHeightInPoints(30);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue(title);
        CellStyle titleStyle = workbook.createCellStyle();
        titleStyle.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
        titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        titleStyle.setAlignment(HorizontalAlignment.LEFT);
        titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        font.setColor(IndexedColors.WHITE.getIndex());
        titleStyle.setFont(font);
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, columnCount - 1));
        sheet.createFreezePane(0, 2);
    }
}
