package com.huake.erp.business.service.printutils;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.business.util.JhJsonUtils;
import com.huake.erp.user.service.IBizPrintService;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Excel 打印-明细行自动扩展工具
 * <p>
 * 批量打印分支用无名 FillWrapper 合并填充列表, 且 {@code forceNewRow=false};
 * EasyExcel 内置的 forceNewRow 插行以「最后一个占位行」为锚点, 对「页脚(备注/合计/审批人等)
 * 夹在明细与其他列表区之间」的模板不生效, 明细条数超过模板占位行数时会直接覆盖表尾,
 * 表现为表格串行。
 * <p>
 * 注意: EasyExcel 在第一次 fill 时就会把模板中所有 {@code {}} 占位符文本从单元格中擦除,
 * 因此任何在 fill 之后按占位符文本定位插行的方式都会失效。
 * <p>
 * 本工具在创建 ExcelWriter 之前对模板字节做预处理: 按列表数据条数在首个列表占位行
 * ({@code {.} 开头)下方插入空白行(仅复制样式与合并区域, 不复制占位文本),
 * 使填充时明细数据在预留区内铺开, 不再越界覆盖表尾。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
public final class PrintRowExpandUtil {

    /**
     * 列表占位符前缀({.xxx})
     */
    private static final String LIST_PLACEHOLDER_PREFIX = "{.";

    private PrintRowExpandUtil() {
    }

    /**
     * 按模板列表占位数据条数对打印模板做插行预处理(必须在创建 ExcelWriter 之前调用)
     * <p>
     * EasyExcel 第一次 fill 时就会把模板中所有占位符文本从单元格擦除, 之后无法再按占位符定位插行。
     * 取模板首个列表占位行所属分组的数据条数计算插行数, 其余列表分组(如审批人)在各自占位行
     * 锚点填充, 随整体下移, 不受影响。
     *
     * @param templateStream 模板流(须为可重复读取的缓冲流)
     * @param dataGroupMap   模板占位符分组
     * @param rsMap          业务数据
     * @return 预处理后的模板流; 无需插行时返回原流
     */
    public static InputStream expandTemplateRows(InputStream templateStream,
                                                 Map<String, List<String>> dataGroupMap,
                                                 Map<String, Object> rsMap) {
        try {
            int firstGroupSize = countFirstListGroupData(dataGroupMap, rsMap);
            if (firstGroupSize <= 1) {
                return templateStream;
            }
            byte[] templateBytes = templateStream.readAllBytes();
            byte[] expandedBytes = expandTemplateRows(templateBytes, firstGroupSize);
            // 原流已被 readAllBytes 消费，无论是否插行都必须返回基于完整字节的新流，
            // 否则 withTemplate 收到空流报 EmptyFileException(Create workbook failure)
            return new ByteArrayInputStream(expandedBytes);
        } catch (Exception e) {
            log.error("[print-expand] 模板插行预处理失败, 按原模板填充", e);
            return templateStream;
        }
    }

    /**
     * 统计模板首个列表占位行所属分组的数据条数
     * <p>
     * 模板占位符按扫描顺序收集, 「列表」分组首个 key 即模板中首个列表占位行所属分组,
     * 与 {@link #expandTemplateRows(byte[], int)} 按首个占位行插行的锚点一致。
     *
     * @param dataGroupMap 模板占位符分组
     * @param rsMap        业务数据
     * @return 首个列表分组的数据条数, 无列表数据时返回 1
     */
    public static int countFirstListGroupData(Map<String, List<String>> dataGroupMap, Map<String, Object> rsMap) {
        if (Objects.isNull(dataGroupMap) || !dataGroupMap.containsKey("列表")) {
            return 1;
        }
        List<String> loopListKeys = new ArrayList<>(dataGroupMap.get("列表"));
        loopListKeys.remove("行号");
        if (CollUtil.isEmpty(loopListKeys)) {
            return 1;
        }
        // 与批量打印分支 dealPrintListDataHandler 一致: 按最后一个"-"取分组 key
        String firstKey = loopListKeys.get(0);
        int lastDashIndex = firstKey.lastIndexOf(StrPool.DASHED);
        String groupKey = lastDashIndex > 0 ? firstKey.substring(0, lastDashIndex) : firstKey;
        JSONObject allData = new JSONObject();
        allData.putAll(rsMap);
        Map<String, Object> map = JhJsonUtils.findByKey(allData, groupKey);
        if (Objects.isNull(map) || !(map.get(groupKey) instanceof JSONArray)) {
            return 1;
        }
        JSONArray jsonArray = JSONArray.parseArray(JSONObject.toJSONString(map.get(groupKey)));
        return Math.max(jsonArray.size(), 1);
    }

    /**
     * 按列表数据条数预处理打印模板, 在首个列表占位行下方插入空白行
     * <p>
     * 必须在创建 ExcelWriter(withTemplate)之前调用; 模板已预留足够行、占位行已是最末行
     * 或无列表占位符时原样返回, 对既有模板零影响。
     *
     * @param templateBytes 模板文件字节
     * @param listDataSize  首个列表分组的数据条数
     * @return 处理后的模板字节; 无需插行时原样返回
     */
    public static byte[] expandTemplateRows(byte[] templateBytes, int listDataSize) {
        if (templateBytes == null || templateBytes.length == 0 || listDataSize <= 1) {
            return templateBytes;
        }
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(templateBytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            int tplRowIdx = findListTemplateRow(sheet);
            if (tplRowIdx < 0) {
                log.info("[print-expand] 模板无列表占位符行, 跳过插行");
                return templateBytes;
            }
            // 模板已预留的连续占位行数, 已够用则不插, 避免多出空行
            int reservedRows = countListTemplateRows(sheet, tplRowIdx);
            int insertCount = listDataSize - reservedRows;
            int lastRowNum = sheet.getLastRowNum();
            if (insertCount <= 0) {
                log.info("[print-expand] listDataSize={}, tplRow={}, reservedRows={}, 模板已预留足够行, 跳过插行",
                        listDataSize, tplRowIdx + 1, reservedRows);
                return templateBytes;
            }
            if (tplRowIdx + reservedRows > lastRowNum) {
                // 占位行下方无内容可覆盖, 无需插行
                log.info("[print-expand] 占位行下方无内容, 跳过插行");
                return templateBytes;
            }
            sheet.shiftRows(tplRowIdx + reservedRows, lastRowNum, insertCount, true, false);
            for (int i = 1; i <= insertCount; i++) {
                copyRowStyle(sheet, tplRowIdx, tplRowIdx + reservedRows + i - 1);
            }
            log.info("[print-expand] listDataSize={}, tplRow={}, reservedRows={}, 已插入 {} 行, 新 lastRow={}",
                    listDataSize, tplRowIdx + 1, reservedRows, insertCount, sheet.getLastRowNum());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            log.error("[print-expand] 模板插行预处理失败, 按原模板继续填充", e);
            return templateBytes;
        }
    }

    /**
     * 定位首个列表占位符行(单元格文本含 {@code {.xxx}})
     *
     * @param sheet sheet
     * @return 行号(0-based), 找不到返回 -1
     */
    private static int findListTemplateRow(Sheet sheet) {
        for (int r = sheet.getFirstRowNum(); r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            for (Cell cell : row) {
                if (cell.getCellType() == CellType.STRING
                        && cell.getStringCellValue().contains(LIST_PLACEHOLDER_PREFIX)) {
                    return r;
                }
            }
        }
        return -1;
    }

    /**
     * 统计从首个占位行向下连续预留的占位行数
     *
     * @param sheet    sheet
     * @param startRow 首个占位行(0-based)
     * @return 连续占位行数, 至少为 1
     */
    private static int countListTemplateRows(Sheet sheet, int startRow) {
        int count = 0;
        for (int r = startRow; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null || !rowHasListPlaceholder(row)) {
                break;
            }
            count++;
        }
        return Math.max(count, 1);
    }

    private static boolean rowHasListPlaceholder(Row row) {
        for (Cell cell : row) {
            if (cell.getCellType() == CellType.STRING
                    && cell.getStringCellValue().contains(LIST_PLACEHOLDER_PREFIX)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 复制行样式(高度 + 单元格样式 + 单行合并区域), 不复制单元格内容,
     * 避免占位符文本被复制后参与填充分析产生脏数据
     *
     * @param sheet      sheet
     * @param srcRowIdx  源行
     * @param destRowIdx 目标行
     */
    private static void copyRowStyle(Sheet sheet, int srcRowIdx, int destRowIdx) {
        Row srcRow = sheet.getRow(srcRowIdx);
        if (srcRow == null) {
            return;
        }
        Row destRow = sheet.getRow(destRowIdx);
        if (destRow == null) {
            destRow = sheet.createRow(destRowIdx);
        }
        destRow.setHeight(srcRow.getHeight());
        if (srcRow.getFirstCellNum() < 0) {
            return;
        }
        for (int c = srcRow.getFirstCellNum(); c < srcRow.getLastCellNum(); c++) {
            Cell srcCell = srcRow.getCell(c);
            if (srcCell == null) {
                continue;
            }
            Cell destCell = destRow.getCell(c);
            if (destCell == null) {
                destCell = destRow.createCell(c);
            }
            destCell.setCellStyle(srcCell.getCellStyle());
        }
        for (CellRangeAddress region : sheet.getMergedRegions()) {
            if (region.getFirstRow() == srcRowIdx && region.getLastRow() == srcRowIdx) {
                sheet.addMergedRegion(new CellRangeAddress(destRowIdx, destRowIdx,
                        region.getFirstColumn(), region.getLastColumn()));
            }
        }
    }

    /**
     * 插行计数前应用单据级打印数据处理（如差旅多段行程合成行程信息行/表头行），使插行数与填充行数一致
     *
     * @param printService 单据打印服务
     * @param dataMap      单据打印数据（键为数据源名称，值为替换占位符后的 JSON）
     * @param orderId      单据 id
     */
    public static void applySpecialDealProcessing(IBizPrintService printService, Map<String, Object> dataMap, long orderId) {
        for (Map.Entry<String, Object> entry : dataMap.entrySet()) {
            if (entry.getValue() instanceof JSONObject) {
                printService.specialDealProcessingFields((JSONObject) entry.getValue(), orderId);
            }
        }
    }

    /**
     * 为单占位符 {@code {.全路径}} 的列表单元格补孪生占位符 {@code {前缀.短名}}
     * <p>
     * singlePrint 链路按组命名填充（{@code FillWrapper(组key, values)}），EasyExcel 的
     * {@code prepareData} 对 {@code {.全路径}} 只设 variable（全路径）、prefix 保持 null，
     * 注册进 flag(null)，与命名 FillWrapper 的 flag(组key) 不匹配（UniqueDataFlagKey.equals
     * 比较 wrapperName），导致列表完全不填；补孪生后 setPrefix(组key) 生效方可命中。
     * <p>
     * 仅处理单元格文本为「单个且以 {@code .} 开头的占位符」的情况；已是双占位符
     * （白名单内历史模板）或普通字段占位符的单元格原样保留，幂等安全。
     *
     * @param templateStream 模板流(须为可重复读取的缓冲流)
     * @return 预处理后的模板流; 无需处理时返回原流
     */
    public static InputStream ensureTwinPlaceholders(InputStream templateStream) {
        byte[] templateBytes;
        try {
            templateBytes = templateStream.readAllBytes();
        } catch (Exception e) {
            log.error("[print-expand] 模板读取失败, 按原模板填充", e);
            return templateStream;
        }
        byte[] result = ensureTwinPlaceholders(templateBytes);
        // 原流已被 readAllBytes 消费，无论是否补孪生都必须返回基于完整字节的新流，
        // 否则 withTemplate 收到空流报 EmptyFileException(Create workbook failure)
        return new ByteArrayInputStream(result);
    }

    /**
     * 为单占位符 {@code {.全路径}} 的列表单元格补孪生占位符 {@code {前缀.短名}}（字节级处理）
     * <p>
     * 幂等：已是双占位符或普通字段占位符的单元格原样保留；无匹配时返回原字节数组。
     *
     * @param templateBytes 模板文件字节
     * @return 处理后的模板字节; 无需处理时原样返回
     */
    public static byte[] ensureTwinPlaceholders(byte[] templateBytes) {
        if (templateBytes == null || templateBytes.length == 0) {
            return templateBytes;
        }
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(templateBytes))) {
            boolean changed = false;
            for (Sheet sheet : workbook) {
                for (Row row : sheet) {
                    for (Cell cell : row) {
                        if (cell.getCellType() != CellType.STRING) {
                            continue;
                        }
                        String text = cell.getStringCellValue();
                        if (StrUtil.isBlank(text)) {
                            continue;
                        }
                        // 仅处理「单个且以 . 开头」的列表占位符，如 {.本单数据源-行程明细-费用明细-费用序号}
                        int first = text.indexOf(StrPool.DELIM_START);
                        if (first != 0 || !text.endsWith(StrPool.DELIM_END)
                                || text.indexOf(StrPool.DELIM_START, 1) != -1) {
                            continue;
                        }
                        String inner = text.substring(1, text.length() - 1);
                        if (!inner.startsWith(StrPool.DOT)) {
                            continue;
                        }
                        String fullPath = inner.substring(1);
                        int lastDash = fullPath.lastIndexOf(StrPool.DASHED);
                        if (lastDash <= 0) {
                            continue;
                        }
                        String prefix = fullPath.substring(0, lastDash);
                        String shortName = fullPath.substring(lastDash + 1);
                        cell.setCellValue(text + StrPool.DELIM_START + prefix + StrPool.DOT + shortName + StrPool.DELIM_END);
                        changed = true;
                    }
                }
            }
            if (!changed) {
                return templateBytes;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            log.info("[print-expand] 模板已补孪生占位符");
            return out.toByteArray();
        } catch (Exception e) {
            log.error("[print-expand] 模板孪生占位符预处理失败, 按原模板继续填充", e);
            return templateBytes;
        }
    }
}
