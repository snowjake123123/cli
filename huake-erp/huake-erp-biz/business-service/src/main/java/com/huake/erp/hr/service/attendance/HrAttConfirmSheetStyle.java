package com.huake.erp.hr.service.attendance;

import com.alibaba.excel.write.handler.CellWriteHandler;
import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.handler.context.CellWriteHandlerContext;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteWorkbookHolder;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;

/**
 * 按参考模板设置列宽与首行冻结。
 *
 * @author sunxk
 * @since 2026-10-18
 */
public class HrAttConfirmSheetStyle implements SheetWriteHandler, CellWriteHandler {
    private final int[] widths;
    private CellStyle headerStyle;

    public HrAttConfirmSheetStyle(int... widths) {
        this.widths = widths;
    }

    /**
     * 在通用样式处理后使用参考模板的精确RGB颜色。
     */
    @Override
    public int order() {
        return Integer.MAX_VALUE;
    }

    /**
     * 一张Sheet共享一个样式，避免每个单元格创建样式耗尽Excel上限。
     */
    @Override
    public void afterCellDispose(CellWriteHandlerContext context) {
        if (!Boolean.TRUE.equals(context.getHead())) {
            return;
        }
        if (headerStyle == null) {
            Workbook workbook = context.getWriteWorkbookHolder().getWorkbook();
            headerStyle = workbook.createCellStyle();
            headerStyle.cloneStyleFrom(context.getCell().getCellStyle());
            XSSFCellStyle xssf = (XSSFCellStyle) headerStyle;
            xssf.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 242, (byte) 242, (byte) 242}, null));
            xssf.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        context.getCell().setCellStyle(headerStyle);
    }

    /**
     * 工作表创建后设置固定模板列宽，不依赖内容自适应。
     */
    @Override
    public void afterSheetCreate(WriteWorkbookHolder workbook, WriteSheetHolder holder) {
        Sheet sheet = holder.getSheet();
        sheet.createFreezePane(0, 1);
        for (int column = 0; column < widths.length; column++) {
            sheet.setColumnWidth(column, widths[column] * 256);
        }
    }
}
