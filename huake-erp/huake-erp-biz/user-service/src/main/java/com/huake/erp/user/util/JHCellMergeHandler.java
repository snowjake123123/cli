package com.huake.erp.user.util;

import cn.hutool.core.util.ReflectUtil;
import com.alibaba.excel.metadata.Head;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.write.handler.CellWriteHandler;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteTableHolder;
import com.huake.erp.model.base.annotation.CellMergeField;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * @description: excel表格单元格合并处理器
 * @author: kimi
 * @create: 2024-04-19
 **/
public class JHCellMergeHandler implements CellWriteHandler {

    /**
     * 从第几行开始合并，如果表头占两行，这个数字就是2
     */
    private int mergeRowIndex;
    private Map<Integer, List<Integer>> mergeIndexKeyMap = new HashMap<>();

    public JHCellMergeHandler() {
    }


    public JHCellMergeHandler(int mergeRowIndex, Class<?> clz) {
        this.mergeRowIndex = mergeRowIndex;
        Field[] fields = ReflectUtil.getFields(clz, f -> f.isAnnotationPresent(CellMergeField.class));
        if (fields.length > 0) {
            for (int i = 0; i < fields.length; i++) {
                CellMergeField mergeField = fields[i].getAnnotation(CellMergeField.class);
                mergeIndexKeyMap.put(mergeField.index(), Arrays.stream(mergeField.mergeKey()).boxed().toList());
            }
        }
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
        //当前行
        int curRowIndex = cell.getRowIndex();
        //当前列
        int curColIndex = cell.getColumnIndex();


        if (curRowIndex > mergeRowIndex) {
            //获取当前行和上一行
            Row currenRow = cell.getSheet().getRow(curRowIndex);
            Row preRow = cell.getSheet().getRow(curRowIndex - 1);
            if (preRow == null) {
                return;
            }
            //判断当前列是否需要合并
            if (mergeIndexKeyMap.containsKey(curColIndex)) {
                //获取合并索引
                List<Integer> mergeKey = mergeIndexKeyMap.get(curColIndex);
                AtomicBoolean isMerge = new AtomicBoolean(true);
                //循环判断当前行的合并索引列的数据和上一行的合并索引列数据，通过上一行数据是否相同进行合并
                for (Integer key : mergeKey) {
                    //获取上一行和当前行的单元格
                    Cell preKeyCell = preRow.getCell(key);
                    Cell currenFirstCell = currenRow.getCell(key);
                    //获取单元格数据
                    Object preKeyCellDate = preKeyCell.getCellType() == CellType.STRING ? preKeyCell.getStringCellValue() :
                            preKeyCell.getNumericCellValue();
                    Object currentKeyCellData = currenFirstCell.getCellType() == CellType.STRING ? currenFirstCell.getStringCellValue() :
                            currenFirstCell.getNumericCellValue();
                    //判断是否需要合并
                    if (!Objects.equals(preKeyCellDate, currentKeyCellData)) {
                        isMerge.set(false);
                        break;
                    }
                }
                //判断是否需要合并
                if (isMerge.get()) {
                    Cell preCell = preRow.getCell(curColIndex);
                    mergeWithPrevRow(writeSheetHolder, cell, preCell, curRowIndex, curColIndex);
                }
            }
        }
    }

    private void mergeWithPrevRow(WriteSheetHolder writeSheetHolder, Cell cell, Cell preCell, int curRowIndex, int curColIndex) {
        //获取当前行的当前列的数据和上一行的当前列列数据，通过上一行数据是否相同进行合并
        Object curData = cell.getCellType() == CellType.STRING ? cell.getStringCellValue() :
                cell.getNumericCellValue();
        Object preData = preCell.getCellType() == CellType.STRING ? preCell.getStringCellValue() :
                preCell.getNumericCellValue();
        // 比较当前行的第一列的单元格与上一行是否相同，相同合并当前单元格与上一行
        if (curData.equals(preData)) {
            Sheet sheet = writeSheetHolder.getSheet();
            List<CellRangeAddress> mergeRegions = sheet.getMergedRegions();
            boolean isMerged = false;
            for (int i = 0; i < mergeRegions.size() && !isMerged; i++) {
                CellRangeAddress cellRangeAddr = mergeRegions.get(i);
                // 若上一个单元格已经被合并，则先移出原有的合并单元，再重新添加合并单元
                if (cellRangeAddr.isInRange(curRowIndex - 1, curColIndex)) {
                    sheet.removeMergedRegion(i);
                    cellRangeAddr.setLastRow(curRowIndex);
                    sheet.addMergedRegion(cellRangeAddr);
                    isMerged = true;
                }
            }
            // 若上一个单元格未被合并，则新增合并单元
            if (!isMerged) {
                CellRangeAddress cellRangeAddress = new CellRangeAddress(curRowIndex - 1, curRowIndex, curColIndex,
                        curColIndex);
                sheet.addMergedRegion(cellRangeAddress);
            }
        }
    }
}
