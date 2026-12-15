package com.huake.erp.user.util;

import com.alibaba.excel.metadata.Head;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.write.handler.CellWriteHandler;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteTableHolder;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;

import java.util.List;
import java.util.Map;

/**
 * @description: excel表格错误消息样式处理
 * @author: kimi
 * @create: 2024-06-07
 **/
public class JHErrorMessageCellStyleHandler implements CellWriteHandler {

    private int errorMessageColumnIndex;
    private Map<Integer, String> errorMessageMap;

    public JHErrorMessageCellStyleHandler() {
    }


    public JHErrorMessageCellStyleHandler(int errorMessageColumnIndex, Map<Integer, String> errorMessageMap) {
        this.errorMessageColumnIndex = errorMessageColumnIndex;
        this.errorMessageMap = errorMessageMap;
    }


    @Override
    public void beforeCellCreate(WriteSheetHolder writeSheetHolder, WriteTableHolder writeTableHolder, Row row,
                                 Head head, Integer integer, Integer integer1, Boolean aBoolean) {

    }

    @Override
    public void afterCellCreate(WriteSheetHolder writeSheetHolder, WriteTableHolder writeTableHolder, Cell cell,
                                Head head, Integer integer, Boolean aBoolean) {

    }


    @Override
    public void afterCellDataConverted(WriteSheetHolder writeSheetHolder, WriteTableHolder writeTableHolder, WriteCellData<?> cellData,
                                       Cell cell, Head head, Integer relativeRowIndex, Boolean isHead) {

    }

    @Override
    public void afterCellDispose(WriteSheetHolder writeSheetHolder, WriteTableHolder writeTableHolder,
                                 List<WriteCellData<?>> cellDataList, Cell cell, Head head, Integer relativeRowIndex, Boolean isHead) {
        //当前列
        int curColIndex = cell.getColumnIndex();
        int curRowIndex = cell.getRowIndex();
        if (curColIndex == errorMessageColumnIndex) {
            Workbook workbook = cell.getSheet().getWorkbook();
            CellStyle cellStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setColor(IndexedColors.RED.getIndex());
            cellStyle.setFont(font);
            cell.setCellStyle(cellStyle);
            if (errorMessageMap.containsKey(curRowIndex)) {
                cell.setCellValue(errorMessageMap.get(curRowIndex));
            }
        }
    }
}
