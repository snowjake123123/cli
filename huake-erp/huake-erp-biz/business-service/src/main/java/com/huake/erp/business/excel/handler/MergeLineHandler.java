package com.huake.erp.business.excel.handler;

import com.alibaba.excel.metadata.Head;
import com.alibaba.excel.write.merge.AbstractMergeStrategy;
import com.huake.erp.model.base.constants.NumberConstants;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;

import java.util.List;
import java.util.Objects;

/**
 * excel 存在行时多列合并的结果 需要此类来处理
 *
 * @author heyangyang
 * @since 2024-06-14
 */
public class MergeLineHandler extends AbstractMergeStrategy {
    @Override
    protected void merge(Sheet sheet, Cell cell, Head head, Integer relativeRowIndex) {
        // 如果relativeRowIndex为空或者等于0，直接返回，不进行合并操作
        if (relativeRowIndex == null || relativeRowIndex == NumberConstants.ZERO) {
            return;
        }

        // 获取当前单元格的行索引和列索引
        int rowIndex = cell.getRowIndex();
        int colIndex = cell.getColumnIndex();

        // 获取当前单元格所在的Sheet对象
        sheet = cell.getSheet();

        // 获取上一行的行对象
        Row preRow = sheet.getRow(rowIndex - NumberConstants.ONE);
        // 如果上一行不存在，直接返回，不进行合并操作
        if (Objects.isNull(preRow)) {
            return;
        }

        // 获取上一行中与当前单元格同一列的单元格
        Cell preCell = preRow.getCell(colIndex);
        if (Objects.isNull(preCell)) {
            return;
        }

        // 获取Sheet中所有的合并区域
        List<CellRangeAddress> list = sheet.getMergedRegions();

        // 遍历所有合并区域
        for (int i = 0; i < list.size(); i++) {
            // 获取当前合并区域
            CellRangeAddress cellRangeAddress = list.get(i);

            // 如果上一行单元格在当前合并区域内
            if (cellRangeAddress.containsRow(preCell.getRowIndex()) && cellRangeAddress.containsColumn(preCell.getColumnIndex())) {
                // 获取合并区域的起始列和结束列
                int lastColIndex = cellRangeAddress.getLastColumn();
                int firstColIndex = cellRangeAddress.getFirstColumn();

                // 确保合并区域至少包含2个单元格
                if (firstColIndex == lastColIndex) {
                    // 只有1列，跳过合并
                    continue;
                }

                // 创建一个新的合并区域，从当前单元格的行开始，到当前单元格的行结束，列范围与原合并区域相同
                CellRangeAddress cra = new CellRangeAddress(cell.getRowIndex(), cell.getRowIndex(), firstColIndex, lastColIndex);

                // 检查新的合并区域是否与现有的合并区域重叠
                boolean overlap = list.stream().anyMatch(existingRegion -> existingRegion.intersects(cra));
                if (!overlap) {
                    // 将新的合并区域添加到Sheet中
                    sheet.addMergedRegion(cra);
                    // 按模板源合并区域继承边框，避免无边框模板被自动补边框
                    MergedRegionStyleUtil.copyBorderStyle(sheet, cellRangeAddress, cra, preCell);

                    // 完成合并操作，退出方法
                    return;
                }
            }
        }
    }
}
