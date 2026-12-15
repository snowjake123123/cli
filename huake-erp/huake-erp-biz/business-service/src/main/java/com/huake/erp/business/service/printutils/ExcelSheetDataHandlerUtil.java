package com.huake.erp.business.service.printutils;

import cn.hutool.core.text.StrPool;
import com.huake.erp.business.print.PrintDeleteHideVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.fileupload.FileItem;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 数据处理
 *
 * @author heyangyang
 * @since 2025-02-17
 */
@Slf4j
public class ExcelSheetDataHandlerUtil {

    /**
     * 自动删除行标记
     */
    private static final String DELETE_CELL = "自动删除行";
    /**
     * 自动隐藏行标记
     */
    private static final String HIDE_CELL = "自动隐藏标题";

    /**
     * 处理删除隐藏数据的Excel文件
     * 该方法读取一个Excel文件，删除其中的隐藏数据，并将修改保存到指定的文件中
     *
     * @param item          文件项，用于获取Excel文件的输入流
     * @param fileName      输出文件的名称，将包含处理后的Excel数据
     * @param deleteHideVos 包含要删除的隐藏数据信息的列表
     */
    public static void handlerDeleteHideData(FileItem item, String fileName, List<PrintDeleteHideVo> deleteHideVos) {
        try {
            // 使用try-with-resources确保输入流和Workbook在使用后能被正确关闭
            try (InputStream inputStream = item.getInputStream();
                 Workbook workbook = WorkbookFactory.create(inputStream)) {
                // 获取Excel文件的第一个工作表
                Sheet sheet = workbook.getSheetAt(0);
                // 处理删除隐藏数据
                processDeleteHideData(sheet, deleteHideVos);
                // 使用try-with-resources确保输出流在使用后能被正确关闭
                try (OutputStream outputStream = new FileOutputStream(fileName)) {
                    // 将修改后的工作簿写入输出文件
                    workbook.write(outputStream);
                }
            }
        } catch (IOException e) {
            // 记录错误日志并抛出自定义异常，提示处理Excel文件失败
            log.error("处理Excel文件失败", e);
            throw new ServiceException(BusinessCenterErrorCode.E39465);
        }
    }

    /**
     * 删除隐藏数据的处理函数
     * 该函数用于从给定的FileItem对象中删除隐藏的单元格，并返回修改后的FileItem对象
     *
     * @param item          待处理的Excel文件项
     * @param deleteHideVos 包含要删除的隐藏数据信息的列表
     * @return 返回删除隐藏数据后的FileItem对象
     * @throws ServiceException 当处理Excel文件失败时抛出的服务异常
     */
    public static FileItem handlerDeleteHideData(FileItem item, List<PrintDeleteHideVo> deleteHideVos) {
        try {
            // 使用try-with-resources确保输入流和Workbook在使用后能被正确关闭
            try (InputStream inputStream = item.getInputStream();
                 Workbook workbook = WorkbookFactory.create(inputStream)) {
                // 获取工作簿中的第一个表单
                Sheet sheet = workbook.getSheetAt(0);
                // 调用处理函数删除隐藏数据
                processDeleteHideData(sheet, deleteHideVos);

                // 使用ByteArrayOutputStream暂存修改后的Excel数据
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                workbook.write(outputStream);

                // 创建一个新的FileItem对象来保存修改后的Excel数据
                FileItem modifiedItem = new DiskFileItemFactory().createItem(item.getFieldName(),
                        item.getContentType(), item.isFormField(), item.getName());
                // 将修改后的数据写入到新的FileItem对象中
                try (OutputStream os = modifiedItem.getOutputStream()) {
                    os.write(outputStream.toByteArray());
                }
                // 返回修改后的FileItem对象
                return modifiedItem;
            }
        } catch (IOException e) {
            // 记录错误日志并抛出自定义异常
            log.error("处理Excel文件失败", e);
            throw new ServiceException(BusinessCenterErrorCode.E39465);
        }
    }

    /**
     * 排序处理
     */
    private static final Comparator<PrintDeleteHideVo> DELETE_HIDE_VO_COMPARATOR = (o1, o2) -> {
        int typeCompare = Integer.compare(o1.getType(), o2.getType());
        return typeCompare != 0 ? typeCompare : o2.getCurrentRow().compareTo(o1.getCurrentRow());
    };

    /**
     * 处理删除隐藏数据
     * 该方法根据提供的删除隐藏数据列表，对Excel表格中的特定数据进行删除或隐藏处理
     *
     * @param sheet         Excel表格的Sheet对象，用于操作表格
     * @param deleteHideVos 一个包含删除隐藏数据信息的列表，用于指导删除或隐藏操作
     */
    private static void processDeleteHideData(Sheet sheet, List<PrintDeleteHideVo> deleteHideVos) {
        // 对删除隐藏数据列表进行排序，确保按顺序处理
        Collections.sort(deleteHideVos, DELETE_HIDE_VO_COMPARATOR);

        // 遍历删除隐藏数据列表，逐个处理每个删除隐藏项
        for (PrintDeleteHideVo deleteHideVo : deleteHideVos) {
            // 获取当前要处理的单元格的行号和列号
            Integer currentRow = deleteHideVo.getCurrentRow();
            Integer currentCol = deleteHideVo.getCurrentCol();
            // 获取当前行对象
            Row row = sheet.getRow(currentRow);
            // 如果当前行为空，则跳过当前循环，处理下一个删除隐藏项
            if (Objects.isNull(row)) {
                continue;
            }

            // 获取当前列对象
            Cell cell = row.getCell(currentCol);
            // 如果当前列存在且类型为字符串
            if (cell != null && cell.getCellType() == CellType.STRING) {
                // 获取单元格的字符串值
                String value = cell.getStringCellValue();
                // 如果单元格的值与预期的值不匹配，则跳过当前循环，处理下一个删除隐藏项
                if (!getReplace(value).equals(getReplace(deleteHideVo.getValue()))) {
                    continue;
                }
                // 根据删除隐藏项的类型执行不同的操作
                if (deleteHideVo.getType() == 0) {
                    // 隐藏逻辑（如果需要）
                    // 将指定替换列的单元格内容清空，以实现隐藏效果
                    cell = sheet.getRow(currentRow).getCell(deleteHideVo.getReplaceCurrentCol());
                    if (cell == null) {
                        continue;
                    }
                    if (!value.contains(DELETE_CELL) && !(getReplace(value).split(StrPool.COLON).length > 1) && !(getReplace(value).split("：").length > 1)) {
                        cell.setCellValue(StringUtils.EMPTY);
                    } else {
                        cell.setCellValue(getReplaceCol(value));
                    }
                } else if (deleteHideVo.getType() == 1) {
                    // 去除占位符为空删除逻辑
                    if (getReplace(value).equals(StringUtils.EMPTY)) {
                        // 移除合并区域
                        // 遍历所有合并区域，找到与当前行匹配的合并区域并移除
                        for (CellRangeAddress mergedRegion : sheet.getMergedRegions()) {
                            if (mergedRegion.getFirstRow() == currentRow && mergedRegion.getLastRow() == currentRow) {
                                sheet.removeMergedRegion(sheet.getMergedRegions().indexOf(mergedRegion));
                            }
                        }
                        // 删除逻辑
                        // 根据删除行数，将当前行及其后的行向上移动，以实现删除效果
                        int deleteRow = deleteHideVo.getDeleteRow();
                        sheet.shiftRows(deleteHideVo.getCurrentRow() + deleteRow, sheet.getLastRowNum() + 1, -deleteRow); // 向上移动deleteRowCount行
                    } else {
                        cell.setCellValue(getReplace(value));
                    }
                }
            }
        }
    }

    private static @NotNull String getReplace(String value) {
        return value.trim().replace(DELETE_CELL, StringUtils.EMPTY).replace(HIDE_CELL, StringUtils.EMPTY)
                .replace(StrPool.BRACKET_START, StringUtils.EMPTY).replace(StrPool.BRACKET_END, StringUtils.EMPTY);
    }

    private static @NotNull String getReplaceCol(String value) {
        return value.trim().replace(StrPool.BRACKET_START + HIDE_CELL + StrPool.BRACKET_END, StringUtils.EMPTY);
    }
}
