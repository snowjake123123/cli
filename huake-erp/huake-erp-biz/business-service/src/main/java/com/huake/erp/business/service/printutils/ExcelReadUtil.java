package com.huake.erp.business.service.printutils;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.enums.CellExtraTypeEnum;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.metadata.CellExtra;
import com.alibaba.excel.read.metadata.holder.ReadRowHolder;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.google.common.collect.Lists;
import com.huake.erp.business.print.PrintDeleteHideVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.system.entity.SysFileRelated;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * excel读取数据
 *
 * @author heyangyang
 * @since 2025-02-14
 */
public class ExcelReadUtil {

    /**
     * 读取Excel第一个Sheet页中的所有数据（考虑合并单元格），并尽量保持数据原始形态返回。
     *
     * @param inputStream Excel文件的输入流
     * @return 二维字符串数组，每个内部列表代表一行数据，字符串内容尽量保持原始单元格数据形态
     */
    @SneakyThrows
    public static String readComplexSheet(InputStream inputStream, SysFileRelated fileRelated) {
        List<List<String>> allRows = new ArrayList<>();
        ExcelTypeEnum excelType = ExcelTypeEnum.XLSX;
        if (Objects.nonNull(fileRelated) && "xls".equals(fileRelated.getFileExt())) {
            throw new ServiceException(BusinessCenterErrorCode.E39439);
        }
        // 自定义监听器处理复杂情况，包括合并单元格
        EasyExcel.read(inputStream, new AnalysisEventListener<Map<Integer, String>>() {
            final Map<Integer, Integer> mergeInfo = new HashMap<>(); // 存储合并单元格信息，key为起始行，value为结束行
            int lastRowIndex = -1; // 上一行的索引，用于处理合并单元格


            /**
             * 读取表头内容
             */
            @Override
            public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
            }

            /**
             * 一行一行的读取excel内容
             */
            @Override
            public void invoke(Map<Integer, String> data, AnalysisContext context) {
                if (data == null || data.isEmpty()) {
                    return;
                }

                int curRowIndex = context.readRowHolder().getRowIndex();

                // 处理合并单元格
                for (Map.Entry<Integer, String> entry : data.entrySet()) {
                    Integer columnIndex = entry.getKey();
                    if (!mergeInfo.containsKey(columnIndex) || curRowIndex > mergeInfo.get(columnIndex)) {
                        // 新的合并单元格开始或非合并单元格，直接添加
                        if (lastRowIndex != curRowIndex) {
                            allRows.add(new ArrayList<>());
                        }
                        allRows.get(allRows.size() - 1).add(entry.getValue());
                        mergeInfo.put(columnIndex, curRowIndex);
                    } else {
                        // 合并单元格，使用上一单元格的值
                        if (!allRows.isEmpty() && allRows.get(allRows.size() - 1).size() > columnIndex) {
                            allRows.get(allRows.size() - 1).set(columnIndex, entry.getValue());
                        }
                    }
                }
                lastRowIndex = curRowIndex;
            }

            /**
             * 读取完成操作
             */
            @Override
            public void doAfterAllAnalysed(AnalysisContext context) {
                // 所有数据解析完毕后的操作，这里可以省略或添加清理工作
            }
        }).excelType(excelType).headRowNumber(0).sheet().doRead();


        if (CollUtil.isNotEmpty(allRows)) {
            StringBuilder allStr = new StringBuilder();
            for (List<String> list : allRows) {
                allStr.append(String.join("", list).replaceAll("null", ""));
            }
            return allStr.toString();
        }
        inputStream.close();
        return "";
    }

    /**
     * 自动删除行标记
     */
    private static final String DELETE_CELL = "自动删除行";
    /**
     * 自动隐藏行标记
     */
    private static final String HIDE_CELL = "自动隐藏标题";
    /**
     * 替换单元格标记
     */
    private static final String REPLACE_CELL = "\\{.*?\\}";

    /**
     * 读取数据
     *
     * @param inputStream 输入流
     * @return 返回的数据
     */
    @SneakyThrows
    public static List<PrintDeleteHideVo> readData(InputStream inputStream) {
        List<PrintDeleteHideVo> result = Lists.newArrayList();

        // 自定义监听器处理复杂情况，包括合并单元格
        EasyExcel.read(inputStream, new AnalysisEventListener<Map<Integer, String>>() {
            @Override
            public void invoke(Map<Integer, String> data, AnalysisContext context) {
                if (data == null || data.isEmpty()) {
                    return;
                }

                ReadRowHolder readRowHolder = context.readRowHolder();
                int curRowIndex = readRowHolder.getRowIndex(); // 当前行号
                int curColIndex; // 当前列号

                // 处理每一行的数据
                for (Map.Entry<Integer, String> entry : data.entrySet()) {
                    curColIndex = entry.getKey(); // 当前列号
                    String cellValue = entry.getValue();

                    if (StringUtils.isBlank(cellValue)) {
                        continue;
                    }
                    if (cellValue.contains(HIDE_CELL)) {
                        result.add(getPrintDeleteHideVo(curRowIndex, curColIndex, cellValue, 0));
                    }
                    if (cellValue.contains(DELETE_CELL)) {
                        result.add(getPrintDeleteHideVo(curRowIndex, curColIndex, cellValue, 1));
                    }
                }
            }

            private PrintDeleteHideVo getPrintDeleteHideVo(int curRowIndex, int curColIndex, String cellValue, int type) {
                PrintDeleteHideVo deleteHideVo = new PrintDeleteHideVo();
                deleteHideVo.setCurrentRow(curRowIndex);
                deleteHideVo.setCurrentCol(curColIndex);
                String value = cellValue.replaceAll(REPLACE_CELL, StringUtils.EMPTY);
                deleteHideVo.setValue(value);
                deleteHideVo.setType(type);
                deleteHideVo.setCurrentCol(curColIndex);
                deleteHideVo.setReplaceCurrentCol(curColIndex);
                if (type == 0 && StringUtils.isBlank(value)) {
                    deleteHideVo.setReplaceCurrentCol(curColIndex - 1);
                }
                return deleteHideVo;
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext context) {
                // 所有数据解析完毕后的操作
            }

            @Override
            public void extra(CellExtra extra, AnalysisContext context) {
                if (CollUtil.isEmpty(result)) {
                    return;
                }
                // 处理额外的单元格信息，如合并单元格
                if (extra.getType() != CellExtraTypeEnum.MERGE) {
                    return;
                }
                for (PrintDeleteHideVo deleteHideVo : result) {
                    if (deleteHideVo.getCurrentRow() >= extra.getFirstRowIndex() && deleteHideVo.getCurrentRow() <= extra.getLastRowIndex()) {
                        deleteHideVo.setDeleteRow(extra.getLastRowIndex() - extra.getFirstRowIndex() + 1);
                    }
                }
            }
        }).extraRead(CellExtraTypeEnum.MERGE).excelType(ExcelTypeEnum.XLSX).headRowNumber(0).sheet().doRead();
        return result;
    }
}
