package com.huake.erp.fms.service.customsgoods.parser;

import com.alibaba.excel.EasyExcel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 货物报关单批量导入模板解析器。
 * <p>
 * 单一窗口导出的《单一窗口海关数据批量入》.xls 实际为 Excel 2003 HTML 格式（文件头为
 * &lt;html&gt;，EasyExcel/POI 无法解析），因此做双通道兼容：
 * <ol>
 *   <li>HTML 格式（文件头 "&lt;"）—— Jsoup 解析 table；</li>
 *   <li>真 Excel（PK 头 xlsx / OLE2 头老版 xls）—— EasyExcel 无模型按行读取。</li>
 * </ol>
 * 表头位于第 2 行（第 1 行为「单一窗口海关数据」标题），18 列名称与顺序强制校验（R-02 文件级校验），
 * 数据行从第 3 行开始，rowNumber 即 Excel 展示行号。
 * </p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
public final class FmsTaxRefundCustomsGoodsBatchFileParser {

    /** 批量模板 18 列表头，顺序不可变（PRD 表 4-2 / 开发文档 4.7.1） */
    public static final List<String> EXPECTED_HEADERS = List.of(
            "统一编号", "海关编号", "境内收发货人", "境内收发货人18位社会信用代码",
            "提运单号", "进出口日期", "监管方式", "合同协议号", "商品项数",
            "运输工具名称", "航次号", "报关状态", "是否查验", "申报单位名称",
            "进出口标志", "申报地海关", "入境/离境口岸", "集装箱数");

    /** 数据行上限（R-02 文件级校验） */
    public static final int MAX_DATA_ROWS = 5000;

    /** 模板文件大小上限 20MB（R-02 文件级校验） */
    public static final long MAX_FILE_SIZE = 20 * 1024 * 1024L;

    private FmsTaxRefundCustomsGoodsBatchFileParser() {
    }

    /**
     * 解析批量模板文件。
     *
     * @param content  文件字节
     * @param fileName 文件名（日志用）
     * @return 解析结果；fileError 非空表示文件级校验不通过，整体不导入
     */
    public static BatchParseResult parse(byte[] content, String fileName) {
        BatchParseResult result = new BatchParseResult();
        if (content == null || content.length == 0) {
            result.setFileError("文件内容为空");
            return result;
        }
        List<List<String>> allRows = isHtml(content) ? readHtml(content, result) : readExcel(content, fileName, result);
        if (result.getFileError() != null) {
            return result;
        }

        // 定位表头行：第一个列数 >= 18 的行（标题行仅 1 个单元格）
        int headerIdx = -1;
        for (int i = 0; i < allRows.size(); i++) {
            if (allRows.get(i).size() >= EXPECTED_HEADERS.size()) {
                headerIdx = i;
                break;
            }
        }
        if (headerIdx < 0) {
            result.setFileError("未找到 18 列表头行，请确认为单一窗口导出的批量模板");
            return result;
        }

        // 表头逐列名称校验（顺序不可变）
        List<String> headerRow = allRows.get(headerIdx);
        for (int c = 0; c < EXPECTED_HEADERS.size(); c++) {
            String actual = c < headerRow.size() ? nullToEmpty(headerRow.get(c)) : "";
            if (!EXPECTED_HEADERS.get(c).equals(actual)) {
                result.setFileError("表头第 " + (c + 1) + " 列与模板不一致：应为「"
                        + EXPECTED_HEADERS.get(c) + "」，实际「" + actual + "」");
                return result;
            }
        }

        // 数据行（rowNumber = 行索引 + 1，即 Excel 展示行号；表头位于第 2 行，数据从第 3 行开始）
        for (int i = headerIdx + 1; i < allRows.size(); i++) {
            List<String> row = allRows.get(i);
            if (row.isEmpty() || row.stream().allMatch(s -> s == null || s.trim().isEmpty())) {
                continue;
            }
            LinkedHashMap<String, String> cells = new LinkedHashMap<>(EXPECTED_HEADERS.size());
            for (int c = 0; c < EXPECTED_HEADERS.size(); c++) {
                cells.put(EXPECTED_HEADERS.get(c), c < row.size() ? nullToEmpty(row.get(c)) : "");
            }
            result.getRows().add(new RowData(i + 1, cells));
        }

        if (result.getRows().size() > MAX_DATA_ROWS) {
            result.setFileError("数据行超过 " + MAX_DATA_ROWS + " 行上限，当前 " + result.getRows().size() + " 行");
            result.getRows().clear();
        }
        return result;
    }

    /**
     * HTML 格式（单一窗口默认导出）逐 tr 提取单元格文本。
     */
    private static List<List<String>> readHtml(byte[] content, BatchParseResult result) {
        try {
            Document doc = Jsoup.parse(new String(content, StandardCharsets.UTF_8));
            List<List<String>> rows = new ArrayList<>();
            for (Element tr : doc.select("tr")) {
                Elements ths = tr.select("th");
                Elements tds = tr.select("td");
                if (!ths.isEmpty()) {
                    rows.add(ths.stream().map(t -> t.text().trim()).collect(Collectors.toList()));
                } else {
                    rows.add(tds.stream().map(t -> t.text().trim()).collect(Collectors.toList()));
                }
            }
            return rows;
        } catch (Exception e) {
            log.error("批量模板 HTML 解析失败", e);
            result.setFileError("文件解析失败，请确认为单一窗口导出的批量模板");
            return Collections.emptyList();
        }
    }

    /**
     * 真 Excel（xlsx/xls）无模型按行读取。
     */
    private static List<List<String>> readExcel(byte[] content, String fileName, BatchParseResult result) {
        try {
            List<Map<Integer, String>> maps = EasyExcel.read(new ByteArrayInputStream(content))
                    .headRowNumber(0)
                    .sheet(0)
                    .doReadSync();
            List<List<String>> rows = new ArrayList<>(maps.size());
            for (Map<Integer, String> map : maps) {
                if (map.isEmpty()) {
                    rows.add(Collections.emptyList());
                    continue;
                }
                int max = Collections.max(map.keySet());
                List<String> cells = new ArrayList<>(max + 1);
                for (int i = 0; i <= max; i++) {
                    cells.add(map.get(i) == null ? "" : normalizeNumeric(String.valueOf(map.get(i)).trim()));
                }
                rows.add(cells);
            }
            return rows;
        } catch (Exception e) {
            log.error("批量模板 Excel 解析失败, fileName={}", fileName, e);
            result.setFileError("文件解析失败，请确认为单一窗口导出的批量模板");
            return Collections.emptyList();
        }
    }

    /**
     * HTML 文件判定：内容以 "&lt;" 开头（含 &lt;html、&lt;!DOCTYPE 等）
     */
    private static boolean isHtml(byte[] content) {
        int i = 0;
        while (i < content.length && (content[i] == ' ' || content[i] == '\t' || content[i] == '\r' || content[i] == '\n'
                || (content[i] & 0xFF) == 0xEF || (content[i] & 0xFF) == 0xBB || (content[i] & 0xFF) == 0xBF)) {
            i++;
        }
        return i < content.length && content[i] == '<';
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    /**
     * 数字归一：Excel 通道读出的数值单元格可能为科学计数法（如 4.2582E+17，18 位报关单号经 Excel
     * 数值化后常见），统一转 plain string（425820269900000000），避免同值两种文案导致误判；
     * 非数字文本（日期串、abc 等）原样返回。
     */
    private static String normalizeNumeric(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String v = value.trim();
        if (v.matches("-?\\d+(\\.\\d+)?([Ee][+-]?\\d+)?")) {
            try {
                return new java.math.BigDecimal(v).toPlainString();
            } catch (NumberFormatException ignored) {
                // 非法数字串按原值返回
            }
        }
        return v;
    }

    /**
     * 批量模板解析结果。
     */
    @Data
    public static class BatchParseResult {

        /** 数据行（rowNumber 为 Excel 展示行号） */
        private List<RowData> rows = new ArrayList<>();

        /** 文件级错误（表头不符/行数超限/无法解析），非空时整体不导入 */
        private String fileError;
    }

    /**
     * 单个数据行。
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RowData {

        /** Excel 展示行号（从 3 开始） */
        private int rowNumber;

        /** 列名 → 单元格文本（18 列，键为 EXPECTED_HEADERS） */
        private LinkedHashMap<String, String> cells;

        public String getCell(String columnName) {
            return cells.getOrDefault(columnName, "");
        }
    }
}
