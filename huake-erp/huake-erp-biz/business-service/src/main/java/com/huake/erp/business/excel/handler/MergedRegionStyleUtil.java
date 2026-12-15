package com.huake.erp.business.excel.handler;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.RegionUtil;

/**
 * 合并单元格样式处理工具
 *
 * @author 杨海生
 * @since 2026-04-25
 */
public final class MergedRegionStyleUtil {

    private static final int BORDER_TOP = 1;
    private static final int BORDER_BOTTOM = 2;
    private static final int BORDER_LEFT = 3;
    private static final int BORDER_RIGHT = 4;

    private MergedRegionStyleUtil() {
    }

    /**
     * 按源合并区域复制边框样式，只复制模板中已存在的边框
     *
     * @param sheet        工作表
     * @param sourceRegion 源合并区域
     * @param targetRegion 目标合并区域
     */
    public static void copyBorderStyle(Sheet sheet, CellRangeAddress sourceRegion, CellRangeAddress targetRegion,
                                       Cell sourceCell) {
        if (sheet == null || sourceRegion == null || targetRegion == null) {
            return;
        }
        CellStyle sourceCellStyle = sourceCell == null ? null : sourceCell.getCellStyle();
        copyTopBorder(sheet, sourceRegion, targetRegion, sourceCellStyle);
        copyBottomBorder(sheet, sourceRegion, targetRegion, sourceCellStyle);
        copyLeftBorder(sheet, sourceRegion, targetRegion, sourceCellStyle);
        copyRightBorder(sheet, sourceRegion, targetRegion, sourceCellStyle);
    }

    private static void copyTopBorder(Sheet sheet, CellRangeAddress sourceRegion, CellRangeAddress targetRegion,
                                      CellStyle fallbackStyle) {
        CellStyle sourceStyle = findHorizontalBorderStyle(sheet, sourceRegion.getFirstRow(),
                sourceRegion.getFirstColumn(), sourceRegion.getLastColumn(), BORDER_TOP);
        sourceStyle = getAvailableStyle(sourceStyle, fallbackStyle, sourceRegion, sheet, BORDER_TOP);
        if (sourceStyle == null || BorderStyle.NONE.equals(sourceStyle.getBorderTop())) {
            return;
        }
        RegionUtil.setBorderTop(sourceStyle.getBorderTop(), targetRegion, sheet);
        RegionUtil.setTopBorderColor(sourceStyle.getTopBorderColor(), targetRegion, sheet);
    }

    private static void copyBottomBorder(Sheet sheet, CellRangeAddress sourceRegion, CellRangeAddress targetRegion,
                                         CellStyle fallbackStyle) {
        CellStyle sourceStyle = findHorizontalBorderStyle(sheet, sourceRegion.getLastRow(),
                sourceRegion.getFirstColumn(), sourceRegion.getLastColumn(), BORDER_BOTTOM);
        sourceStyle = getAvailableStyle(sourceStyle, fallbackStyle, sourceRegion, sheet, BORDER_BOTTOM);
        if (sourceStyle == null || BorderStyle.NONE.equals(sourceStyle.getBorderBottom())) {
            return;
        }
        RegionUtil.setBorderBottom(sourceStyle.getBorderBottom(), targetRegion, sheet);
        RegionUtil.setBottomBorderColor(sourceStyle.getBottomBorderColor(), targetRegion, sheet);
    }

    private static void copyLeftBorder(Sheet sheet, CellRangeAddress sourceRegion, CellRangeAddress targetRegion,
                                       CellStyle fallbackStyle) {
        CellStyle sourceStyle = findVerticalBorderStyle(sheet, sourceRegion.getFirstColumn(),
                sourceRegion.getFirstRow(), sourceRegion.getLastRow(), BORDER_LEFT);
        sourceStyle = getAvailableStyle(sourceStyle, fallbackStyle, sourceRegion, sheet, BORDER_LEFT);
        if (sourceStyle == null || BorderStyle.NONE.equals(sourceStyle.getBorderLeft())) {
            return;
        }
        RegionUtil.setBorderLeft(sourceStyle.getBorderLeft(), targetRegion, sheet);
        RegionUtil.setLeftBorderColor(sourceStyle.getLeftBorderColor(), targetRegion, sheet);
    }

    private static void copyRightBorder(Sheet sheet, CellRangeAddress sourceRegion, CellRangeAddress targetRegion,
                                        CellStyle fallbackStyle) {
        CellStyle sourceStyle = findVerticalBorderStyle(sheet, sourceRegion.getLastColumn(),
                sourceRegion.getFirstRow(), sourceRegion.getLastRow(), BORDER_RIGHT);
        sourceStyle = getAvailableStyle(sourceStyle, fallbackStyle, sourceRegion, sheet, BORDER_RIGHT);
        if (sourceStyle == null || BorderStyle.NONE.equals(sourceStyle.getBorderRight())) {
            return;
        }
        RegionUtil.setBorderRight(sourceStyle.getBorderRight(), targetRegion, sheet);
        RegionUtil.setRightBorderColor(sourceStyle.getRightBorderColor(), targetRegion, sheet);
    }

    private static CellStyle findHorizontalBorderStyle(Sheet sheet, int rowIndex, int firstColumn,
                                                       int lastColumn, int borderPosition) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
            return null;
        }
        for (int columnIndex = firstColumn; columnIndex <= lastColumn; columnIndex++) {
            CellStyle style = getCellStyle(row, columnIndex);
            if (hasBorder(style, borderPosition)) {
                return style;
            }
        }
        return null;
    }

    private static CellStyle findVerticalBorderStyle(Sheet sheet, int columnIndex, int firstRow,
                                                     int lastRow, int borderPosition) {
        for (int rowIndex = firstRow; rowIndex <= lastRow; rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null) {
                continue;
            }
            CellStyle style = getCellStyle(row, columnIndex);
            if (hasBorder(style, borderPosition)) {
                return style;
            }
        }
        return null;
    }

    private static CellStyle getAvailableStyle(CellStyle sourceStyle, CellStyle fallbackStyle,
                                               CellRangeAddress sourceRegion, Sheet sheet, int borderPosition) {
        if (sourceStyle != null) {
            return sourceStyle;
        }
        if (hasBorder(fallbackStyle, borderPosition)) {
            return fallbackStyle;
        }
        return getFirstCellStyle(sheet, sourceRegion);
    }

    private static CellStyle getFirstCellStyle(Sheet sheet, CellRangeAddress region) {
        Row row = sheet.getRow(region.getFirstRow());
        if (row == null) {
            return null;
        }
        return getCellStyle(row, region.getFirstColumn());
    }

    private static CellStyle getCellStyle(Row row, int columnIndex) {
        Cell cell = row.getCell(columnIndex);
        if (cell == null) {
            return null;
        }
        return cell.getCellStyle();
    }

    private static boolean hasBorder(CellStyle style, int borderPosition) {
        if (style == null) {
            return false;
        }
        if (borderPosition == BORDER_TOP) {
            return !BorderStyle.NONE.equals(style.getBorderTop());
        }
        if (borderPosition == BORDER_BOTTOM) {
            return !BorderStyle.NONE.equals(style.getBorderBottom());
        }
        if (borderPosition == BORDER_LEFT) {
            return !BorderStyle.NONE.equals(style.getBorderLeft());
        }
        if (borderPosition == BORDER_RIGHT) {
            return !BorderStyle.NONE.equals(style.getBorderRight());
        }
        return false;
    }
}
