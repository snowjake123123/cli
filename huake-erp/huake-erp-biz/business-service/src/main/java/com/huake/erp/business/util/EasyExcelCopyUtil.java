package com.huake.erp.business.util;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;

/**
 * 复制工具类
 *
 * @author heyangyang
 * @since 2024-08-14
 */
public class EasyExcelCopyUtil {

    /**
     * 复制sheet到另一个excel文件中
     *
     * @param newWorkbook 新文件工作簿
     * @param newSheet    新文件sheet
     * @param oldSheet    老文件sheet
     */
    public static void copySheet(Workbook newWorkbook, Sheet newSheet, Sheet oldSheet) {

        //合并单元格
        int numMergedRegions = oldSheet.getNumMergedRegions();
        for (int i = 0; i < numMergedRegions; i++) {
            CellRangeAddress mergedRegion = oldSheet.getMergedRegion(i);
            newSheet.addMergedRegion(mergedRegion);
        }
        //增加列宽
        int physicalNumberOfCells = oldSheet.getRow(0).getLastCellNum();
        for (int i = 0; i < physicalNumberOfCells; i++) {
            newSheet.setColumnWidth(i, 256 * 20);
        }

        //最大获取行数
        int maxRowSize = oldSheet.getPhysicalNumberOfRows();
        for (int i = 0; i < maxRowSize; i++) {
            Row newRow = newSheet.createRow(i);
            Row oldRow = oldSheet.getRow(i);


            //获取当前行,最大列数
            int maxColSize = oldRow.getLastCellNum();
            for (int j = 0; j < maxColSize; j++) {
                Cell newCell = newRow.createCell(j);
                Cell oldCell = oldRow.getCell(j);
                if (oldCell == null) {
                    continue;
                }
                CellType cellType = oldCell.getCellType();
                switch (cellType) {
                    case NUMERIC:
                        newCell.setCellValue(oldCell.getNumericCellValue());
                        break;
                    case STRING:
                        newCell.setCellValue(oldCell.getStringCellValue());
                        break;
                    case BLANK:
                        break;
                    case ERROR:
                        newCell.setCellValue(oldCell.getErrorCellValue());
                        break;
                    case BOOLEAN:
                        newCell.setCellValue(oldCell.getBooleanCellValue());
                        break;
                    case FORMULA:
                        newCell.setCellFormula(oldCell.getCellFormula());
                        break;
                    default:
                        break;
                }

                //直接copy原cell的样式,定义在遍历行的地方,定义在外面可能出现样式渲染错误
                CellStyle cellStyle = newWorkbook.createCellStyle();
                cellStyle.cloneStyleFrom(oldCell.getCellStyle());
                newCell.setCellStyle(cellStyle);
            }
        }
    }

}
