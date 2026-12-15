package com.huake.erp.business.excel.handler;

import com.alibaba.excel.metadata.Head;
import com.alibaba.excel.write.merge.AbstractMergeStrategy;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFPicture;
import org.apache.poi.xssf.usermodel.XSSFShape;
import org.apache.poi.xssf.usermodel.XSSFSheet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 基于行号的单元格合并处理器
 * 当相邻行的 lineNum 相同时，指定范围内的列会被垂直合并
 * 注意：假设模板中每个字段只占单行单列，不处理多列合并的情况
 *
 * @author 杨海生
 * @since 2026-01-20
 */
@Slf4j
public class LineNumMergeHandler extends AbstractMergeStrategy {

    /**
     * 需要合并的列索引范围 - 结束列（包含）
     * //todo 后期优化，根据字段配置和实体上的@ExcelMergeByLineNum配合处理
     */
    private static final int MERGE_END_COLUMN_INDEX = 15; // 列索引0-15需要合并
    /**
     * lineNum所在的列索引（从0开始）
     */
    private final int lineNumColumnIndex;


    /**
     * 构造函数
     *
     * @param lineNumColumnIndex 行号列索引（从0开始）
     */
    public LineNumMergeHandler(int lineNumColumnIndex) {
        this.lineNumColumnIndex = lineNumColumnIndex;
    }

    /**
     * 默认构造：行号在第0列
     */
    public LineNumMergeHandler() {
        this(0);
    }

    @Override
    protected void merge(Sheet sheet, Cell cell, Head head, Integer relativeRowIndex) {
        // 跳过第一行数据
        if (relativeRowIndex == null || relativeRowIndex == 0) {
            return;
        }

        int currentRowIndex = cell.getRowIndex();
        int currentColIndex = cell.getColumnIndex();

        // 使用 cell.getSheet() 获取 sheet
        Sheet actualSheet = cell.getSheet();

        // 获取当前行和上一行
        Row currentRow = cell.getRow();

        Row previousRow = actualSheet.getRow(currentRowIndex - 1);

        if (currentRow == null || previousRow == null) {
            return;
        }
        // 获取当前行和上一行的lineNum值
        String currentLineNum = getCellValue(currentRow, lineNumColumnIndex);
        String previousLineNum = getCellValue(previousRow, lineNumColumnIndex);

        // 如果lineNum不同或无效，不需要合并
        if (!Objects.equals(currentLineNum, previousLineNum) || currentLineNum == null || currentLineNum.isEmpty()) {
            return;
        }

        // 确保lineNum是有效的数字（只处理数据表格内的行）
        if (!isValidLineNum(currentLineNum) || !isValidLineNum(previousLineNum)) {
            return;
        }

        // 检查当前列是否在需要合并的范围内
        if (currentColIndex < 0 || currentColIndex > MERGE_END_COLUMN_INDEX) {
            return;
        }

        // 检查上一行的对应单元格是否已在合并区域中
        CellRangeAddress existingMerge = findMergeRegion(actualSheet, currentRowIndex - 1, currentColIndex);

        if (existingMerge != null) {
            // 扩展现有合并区域到当前行
            expandMergeRegion(actualSheet, existingMerge, currentRowIndex);
        } else {
            // 创建新的合并区域（从上一行到当前行）
            createMergeRegion(actualSheet, currentRowIndex - 1, currentRowIndex, currentColIndex);
        }
    }

    /**
     * 获取单元格值
     */
    private String getCellValue(Row row, int colIndex) {
        if (row == null) {
            return null;
        }
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            return null;
        }
        try {
            if (cell.getCellType() == CellType.STRING) {
                return cell.getStringCellValue();
            } else if (cell.getCellType() == CellType.NUMERIC) {
                return String.valueOf((int) cell.getNumericCellValue());
            } else if (cell.getCellType() == CellType.BLANK) {
                return "";
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 检查lineNum是否为有效的正整数（只处理数据表格内的行）
     */
    private boolean isValidLineNum(String lineNum) {
        if (lineNum == null || lineNum.isEmpty()) {
            return false;
        }
        try {
            int num = Integer.parseInt(lineNum.trim());
            return num > 0; // 必须是正整数
        } catch (NumberFormatException e) {
            return false; // 不是数字，不处理
        }
    }

    /**
     * 查找表头行索引
     * 表头行的第一列值为 "No." 或 "序号" 或 "行号"
     * 返回-2表示未找到表头
     */
    private int findHeaderRowIndex(Sheet sheet) {
        for (int rowIdx = 0; rowIdx <= sheet.getLastRowNum(); rowIdx++) {
            Row row = sheet.getRow(rowIdx);
            if (row != null) {
                String firstCellValue = getCellValue(row, lineNumColumnIndex);
                if (firstCellValue != null) {
                    String trimmed = firstCellValue.trim();
                    if ("No.".equalsIgnoreCase(trimmed) || "序号".equals(trimmed) || "行号".equals(trimmed)) {
                        return rowIdx + 1;
                    }
                }
            }
        }
        return -2; // 未找到表头
    }

    /**
     * 查找包含指定单元格的合并区域
     */
    private CellRangeAddress findMergeRegion(Sheet sheet, int rowIndex, int colIndex) {
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress region = sheet.getMergedRegion(i);
            if (region.containsRow(rowIndex) && region.containsColumn(colIndex)) {
                return region;
            }
        }
        return null;
    }

    /**
     * 扩展合并区域到新行
     */
    private void expandMergeRegion(Sheet sheet, CellRangeAddress existingMerge, int newRowIndex) {
        // 创建新的合并区域
        CellRangeAddress newRange = new CellRangeAddress(
                existingMerge.getFirstRow(),
                newRowIndex,
                existingMerge.getFirstColumn(),
                existingMerge.getLastColumn()
        );

        // 收集所有与新区域重叠的合并区域（包括原合并区域和当前行的合并区域）
        List<Integer> regionsToRemove = new ArrayList<>();
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress region = sheet.getMergedRegion(i);
            if (region.intersects(newRange)) {
                regionsToRemove.add(i);
            }
        }

        // 从后往前删除，避免索引变化问题
        for (int i = regionsToRemove.size() - 1; i >= 0; i--) {
            sheet.removeMergedRegion(regionsToRemove.get(i));
        }

        // 添加新的合并区域
        addMergeWithBorder(sheet, newRange);
    }

    /**
     * 创建新的合并区域
     * 如果存在重叠的合并区域，先移除再创建
     */
    private void createMergeRegion(Sheet sheet, int startRow, int endRow, int colIndex) {
        CellRangeAddress range = new CellRangeAddress(startRow, endRow, colIndex, colIndex);

        // 先移除所有与新区域重叠的合并区域
        List<Integer> regionsToRemove = new ArrayList<>();
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress existing = sheet.getMergedRegion(i);
            if (existing.intersects(range)) {
                regionsToRemove.add(i);
            }
        }

        // 从后往前删除，避免索引变化问题
        for (int i = regionsToRemove.size() - 1; i >= 0; i--) {
            sheet.removeMergedRegion(regionsToRemove.get(i));
        }

        // 添加新的合并区域
        addMergeWithBorder(sheet, range);
    }

    /**
     * 添加合并区域并设置边框
     */
    private void addMergeWithBorder(Sheet sheet, CellRangeAddress range) {
        try {
            sheet.addMergedRegion(range);
            // 尝试将合并区域内的图片垂直居中
            centerImageInMergedRegion(sheet, range);
        } catch (Exception e) {
            // 忽略合并失败
            log.error("合并单元格失败", e);
        }
    }

    /**
     * 将图片在合并区域内垂直和水平居中
     */
    private void centerImageInMergedRegion(Sheet sheet, CellRangeAddress range) {
        if (!(sheet instanceof XSSFSheet)) {
            return;
        }
        XSSFSheet xssfSheet = (XSSFSheet) sheet;
        if (xssfSheet.getDrawingPatriarch() == null) {
            return;
        }
        XSSFDrawing drawing = xssfSheet.getDrawingPatriarch();

        // 遍历图片，找到起始点在合并区域内的图片
        for (XSSFShape shape : drawing.getShapes()) {
            if (shape instanceof XSSFPicture) {
                XSSFPicture picture = (XSSFPicture) shape;
                XSSFClientAnchor anchor = picture.getClientAnchor();

                if (anchor.getCol1() == range.getFirstColumn() && anchor.getRow1() == range.getFirstRow()) {
                    // 1. 计算合并区域的总宽、总高 (EMU)
                    long regionWidthEmus = getRegionWidthEmus(sheet, range.getFirstColumn(), range.getLastColumn());
                    long regionHeightEmus = getRegionHeightEmus(sheet, range.getFirstRow(), range.getLastRow());

                    // 2. 计算图片当前宽高 (EMU)
                    long imageWidthEmus = getImageWidthEmus(sheet, anchor);
                    long imageHeightEmus = getImageHeightEmus(sheet, anchor);

                    // 3. 检查是否需要缩放 (如果有任意一边超过区域大小，或者你想留一点边距)
                    // 这里简单的逻辑：如果图片宽或高超过了区域，就等比缩小
                    boolean needScale = false;
                    double scale = 1.0;

                    if (imageWidthEmus > regionWidthEmus || imageHeightEmus > regionHeightEmus) {
                        double widthScale = (double) regionWidthEmus / imageWidthEmus;
                        double heightScale = (double) regionHeightEmus / imageHeightEmus;
                        scale = Math.min(widthScale, heightScale);
                        needScale = true;
                    }

                    if (needScale) {
                        imageWidthEmus = (long) (imageWidthEmus * scale);
                        imageHeightEmus = (long) (imageHeightEmus * scale);
                    }

                    // 4. 计算居中所需的左上角偏移量 (相对于合并区域左上角)
                    long targetLeftEmus = (regionWidthEmus - imageWidthEmus) / 2;
                    long targetTopEmus = (regionHeightEmus - imageHeightEmus) / 2;

                    // 5. 设置新的锚点
                    setAnchorPosition(sheet, anchor, range.getFirstColumn(), range.getFirstRow(), targetLeftEmus, targetTopEmus, imageWidthEmus, imageHeightEmus);
                }
            }
        }
    }

    private static final int EMU_PER_PIXEL = 9525;
    private static final int EMU_PER_POINT = 12700;

    private long getRegionWidthEmus(Sheet sheet, int startCol, int endCol) {
        long total = 0;
        for (int c = startCol; c <= endCol; c++) {
            total += (long) (sheet.getColumnWidthInPixels(c) * EMU_PER_PIXEL);
        }
        return total;
    }

    private long getRegionHeightEmus(Sheet sheet, int startRow, int endRow) {
        long total = 0;
        for (int r = startRow; r <= endRow; r++) {
            Row row = sheet.getRow(r);
            float heightPoints = (row != null) ? row.getHeightInPoints() : sheet.getDefaultRowHeightInPoints();
            total += (long) (heightPoints * EMU_PER_POINT);
        }
        return total;
    }

    private long getImageWidthEmus(Sheet sheet, XSSFClientAnchor anchor) {
        long width = 0;
        int c1 = anchor.getCol1();
        int c2 = anchor.getCol2();
        int dx1 = anchor.getDx1();
        int dx2 = anchor.getDx2();

        if (c1 == c2) {
            width = dx2 - dx1;
        } else {
            // 第一列剩余宽度
            width += (long) (sheet.getColumnWidthInPixels(c1) * EMU_PER_PIXEL) - dx1;
            // 中间列完整宽度
            for (int c = c1 + 1; c < c2; c++) {
                width += (long) (sheet.getColumnWidthInPixels(c) * EMU_PER_PIXEL);
            }
            // 最后一列偏移量
            width += dx2;
        }
        return width;
    }

    private long getImageHeightEmus(Sheet sheet, XSSFClientAnchor anchor) {
        long height = 0;
        int r1 = anchor.getRow1();
        int r2 = anchor.getRow2();
        int dy1 = anchor.getDy1();
        int dy2 = anchor.getDy2();

        if (r1 == r2) {
            height = dy2 - dy1;
        } else {
            // 第一行剩余高度
            Row row1 = sheet.getRow(r1);
            float h1 = (row1 != null) ? row1.getHeightInPoints() : sheet.getDefaultRowHeightInPoints();
            height += (long) (h1 * EMU_PER_POINT) - dy1;
            // 中间行完整高度
            for (int r = r1 + 1; r < r2; r++) {
                Row row = sheet.getRow(r);
                float h = (row != null) ? row.getHeightInPoints() : sheet.getDefaultRowHeightInPoints();
                height += (long) (h * EMU_PER_POINT);
            }
            // 最后一列偏移量
            height += dy2;
        }
        return height;
    }

    /**
     * 设置锚点位置
     * @param baseCol 区域起始列
     * @param baseRow 区域起始行
     * @param leftOffsetEmus 目标左边距 (EMU)
     * @param topOffsetEmus 目标上边距 (EMU)
     * @param widthEmus 图片宽 (EMU)
     * @param heightEmus 图片高 (EMU)
     */
    private void setAnchorPosition(Sheet sheet, XSSFClientAnchor anchor, int baseCol, int baseRow,
                                   long leftOffsetEmus, long topOffsetEmus, long widthEmus, long heightEmus) {
        // 设置起始点
        calculateAndSetPoint(sheet, anchor, true, baseCol, baseRow, leftOffsetEmus, topOffsetEmus);
        // 设置结束点
        calculateAndSetPoint(sheet, anchor, false, baseCol, baseRow, leftOffsetEmus + widthEmus, topOffsetEmus + heightEmus);
    }

    private void calculateAndSetPoint(Sheet sheet, XSSFClientAnchor anchor, boolean isStart,
                                      int baseCol, int baseRow, long xOffsetEmus, long yOffsetEmus) {
        // 1. 计算Column和Dx
        int col = baseCol;
        long remainingX = xOffsetEmus;
        while (true) {
            long colWidth = (long) (sheet.getColumnWidthInPixels(col) * EMU_PER_PIXEL);
            if (remainingX < colWidth) {
                break;
            }
            remainingX -= colWidth;
            col++;
        }

        // 2. 计算Row和Dy
        int row = baseRow;
        long remainingY = yOffsetEmus;
        while (true) {
            Row currentRow = sheet.getRow(row);
            float h = (currentRow != null) ? currentRow.getHeightInPoints() : sheet.getDefaultRowHeightInPoints();
            long rowHeight = (long) (h * EMU_PER_POINT);
            if (remainingY < rowHeight) {
                break;
            }
            remainingY -= rowHeight;
            row++;
        }

        if (isStart) {
            anchor.setCol1(col);
            anchor.setDx1((int) remainingX);
            anchor.setRow1(row);
            anchor.setDy1((int) remainingY);
        } else {
            anchor.setCol2(col);
            anchor.setDx2((int) remainingX);
            anchor.setRow2(row);
            anchor.setDy2((int) remainingY);
        }
    }
}
