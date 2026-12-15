package com.huake.erp.fms.service.customsgoods.parser;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 货物报关单单一导入模板解析器（《单一窗口海关数据单个导入》.xlsx，一文件一票）。
 * <p>
 * 仅解析「基本信息&商品信息」与「集装箱信息」两个页签，其余页签不读取不校验（R-02）：
 * <ul>
 *   <li>键值区（标题行之后至商品表头行）：「键、值」相邻两列交替布局，按键名精确匹配取值
 *       （键名统一去除空白后匹配，兼容键内换行与全角括号）；</li>
 *   <li>商品明细：按表头名定位列索引（不硬编码列序），读取 17 个采集列（4.7.3 的 14 个展示列
 *       + 法定第二数量/法定第二计量单位/征免方式），不做必填校验允许无商品行，
 *       项号留空时保留空值，填写时校验为正整数，数量/单价/总价校验为数值；</li>
 *   <li>集装箱页签：可选，按表头名定位列，校验箱号长度；</li>
 *   <li>日期支持 yyyyMMdd / yyyy-MM-dd / yyyy/MM/dd 三种格式（真实导出为 20260812 纯数字）；</li>
 *   <li>合计金额=商品行总价求和+运费数值+保费数值+杂费数值（无商品行含费用）；
 *       费用三项与法定第二数量格式非法仅警示并按 0 入库（numberWarns，不阻断）；
 *       商品项数=商品行数、集装箱数=集装箱页签数据行数、
 *       币别=商品行币制去重首个；监管方式/运输方式/征免方式/成交方式/征免性质等海关代码
 *       原样解析（由导入装配层按海关字典归一为标准 code 入库、未命中置 null，批量导入的中文简称同样反查为 code）。</li>
 * </ul>
 * 文件级失败（报关单号缺失/页签缺失/日期与数值格式非法等）置 fileError 该文件不导入；
 * 必填缺失（进出口标识等）与进出口标志异常仅警示，warnOnly=true 表示该文件跳过不导入但非错误。
 * </p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-06
 */
@Slf4j
public final class FmsTaxRefundCustomsGoodsSingleFileParser {

    /** 基本信息&商品信息页签名（包含匹配） */
    public static final String MAIN_SHEET_KEY = "基本信息";

    /** 集装箱信息页签名（包含匹配） */
    public static final String CONTAINER_SHEET_KEY = "集装箱信息";

    /** 键值区键名 → 归一化匹配（去除所有空白字符后精确比对） */
    private static final String K_IE_FLAG = "进出口标识";
    private static final String K_DISTRICT_CUSTOMS = "申报地海关";
    private static final String K_EXPORT_DATE = "进/出口日期";
    private static final String K_OPERATE_UNIT = "境内收发货人名称";
    private static final String K_OVERSEAS_EN = "境外收发货人名称（外文）";
    private static final String K_OVERSEAS_CN = "境外收发货人名称（中文）";
    private static final String K_DECLARE_UNIT = "申报单位名称";
    private static final String K_TRANSPORT_MODE = "运输方式";
    private static final String K_TRANSPORT_NAME = "运输工具名称";
    private static final String K_VOYAGE_NO = "航次号";
    private static final String K_DECLARE_DATE = "申报日期";
    private static final String K_BILL_NO = "提运单号";
    private static final String K_SUPERVISE_MODE = "监管方式";
    private static final String K_LEVY_TYPE = "征免性质";
    private static final String K_LOADING_PORT = "经停港/指运港";
    private static final String K_DEAL_MODE = "成交方式";
    private static final String K_PACKAGES = "件数";
    private static final String K_PACKAGING_TYPE = "包装种类";
    private static final String K_GROSS_WEIGHT = "毛重（KG）";
    private static final String K_NET_WEIGHT = "净重（KG）";
    private static final String K_TRADE_COUNTRY = "贸易国别（地区）";
    private static final String K_REMARK = "备注";
    private static final String K_RECORD_NO = "备案号";
    private static final String K_UNIFIED_NO = "统一编号";
    private static final String K_CUSTOMS_NO = "报关单号";
    private static final String K_CONTRACT_NO = "合同协议号";
    private static final String K_FREIGHT_VALUE = "运费数值";
    private static final String K_INSURANCE_VALUE = "保费数值";
    private static final String K_OTHER_CHARGE_VALUE = "杂费数值";

    /** 键值区需要采集的键集合（归一化后匹配） */
    private static final Set<String> COLLECT_KEYS = Set.of(
            K_IE_FLAG, K_DISTRICT_CUSTOMS, K_EXPORT_DATE, K_OPERATE_UNIT, K_OVERSEAS_EN, K_OVERSEAS_CN,
            K_DECLARE_UNIT, K_TRANSPORT_MODE, K_TRANSPORT_NAME, K_VOYAGE_NO, K_DECLARE_DATE, K_BILL_NO,
            K_SUPERVISE_MODE, K_LEVY_TYPE, K_LOADING_PORT, K_DEAL_MODE, K_PACKAGES, K_PACKAGING_TYPE, K_GROSS_WEIGHT,
            K_NET_WEIGHT, K_TRADE_COUNTRY, K_REMARK, K_RECORD_NO, K_UNIFIED_NO, K_CUSTOMS_NO, K_CONTRACT_NO,
            K_FREIGHT_VALUE, K_INSURANCE_VALUE, K_OTHER_CHARGE_VALUE);

    /** 商品明细采集列（表头名 → 4.7.3 展示列） */
    private static final String[] ITEM_HEADERS = {
            "项号", "商品编号", "商品名称", "规格型号", "成交数量", "成交计量单位", "单价", "总价",
            "币制", "法定第一数量", "法定第一计量单位", "法定第二数量", "法定第二计量单位", "征免方式",
            "最终目的国（地区）", "原产国（地区）", "境内目的地/境内货源地"};

    /** 单一文件大小上限 20MB（表 4-2b 文件级校验） */
    public static final long MAX_FILE_SIZE = 20 * 1024 * 1024L;

    /** 日期支持格式：真实导出为 yyyyMMdd 纯数字，兼容带分隔符两种 */
    private static final List<String> DATE_PATTERNS = List.of("yyyyMMdd", "yyyy-MM-dd", "yyyy/MM/dd");

    private FmsTaxRefundCustomsGoodsSingleFileParser() {
    }

    /**
     * 解析单一导入文件（一文件一票）。
     *
     * @param content  文件字节
     * @param fileName 文件名（错误文案用）
     * @return 解析结果：fileError 非空=文件级失败；warnOnly=true=警示跳过（进出口标志异常/必填缺失）不导入；否则 data 可用
     */
    public static SingleParseResult parse(byte[] content, String fileName) {
        SingleParseResult result = new SingleParseResult();
        if (content == null || content.length == 0) {
            result.setFileError("《" + fileName + "》文件内容为空，无法导入");
            return result;
        }
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            XSSFSheet mainSheet = findSheet(wb, MAIN_SHEET_KEY);
            if (mainSheet == null) {
                result.setFileError("《" + fileName + "》缺少「基本信息&商品信息」工作表，无法导入");
                return result;
            }
            DataFormatter fmt = new DataFormatter();
            SingleGoodsData data = new SingleGoodsData();

            // 1. 键值区：标题行后逐行按（键, 值）相邻两列采集，遇商品表头行结束
            Map<String, String> kv = new LinkedHashMap<>();
            int headerRowIdx = -1;
            for (int r = 1; r <= mainSheet.getLastRowNum(); r++) {
                Row row = mainSheet.getRow(r);
                if (row == null) {
                    continue;
                }
                if (isItemHeaderRow(row, fmt)) {
                    headerRowIdx = r;
                    break;
                }
                for (int c = 0; c < row.getLastCellNum() - 1; c++) {
                    String key = norm(fmt.formatCellValue(row.getCell(c)));
                    if (key.isEmpty() || !COLLECT_KEYS.contains(key)) {
                        continue;
                    }
                    Cell valueCell = row.getCell(c + 1);
                    String value = fmt.formatCellValue(valueCell).trim();
                    if (K_PACKAGING_TYPE.equals(key) && valueCell != null
                            && valueCell.getCellType() == CellType.NUMERIC && value.matches("[0-9]")) {
                        value = "0" + value;
                    }
                    kv.putIfAbsent(key, value);
                }
            }
            if (headerRowIdx < 0) {
                result.setFileError("《" + fileName + "」未找到商品明细表头行，无法导入");
                return result;
            }

            // 2. 报关单号必填（唯一必填项，缺失该文件导入失败）
            String customsNo = kv.get(K_CUSTOMS_NO);
            if (customsNo == null || customsNo.isEmpty()) {
                result.setFileError("《" + fileName + "》报关单号为空，无法导入");
                return result;
            }
            data.setCustomsNo(customsNo);

            // 3. 进出口标识：E/出口放行；I/进口或其他 → 跳过该文件并警示（R-02 本模块仅导入出口）
            String ieFlagText = kv.getOrDefault(K_IE_FLAG, "");
            if ("E".equalsIgnoreCase(ieFlagText) || "出口".equals(ieFlagText)) {
                data.setIeFlag("E");
            } else {
                result.getWarns().add("《" + fileName + "》进出口标志异常（" + ieFlagText + "），跳过不导入！");
                result.setWarnOnly(true);
                return result;
            }

            // 4. 日期（双格式之外兼容纯数字 yyyyMMdd；非法文件级报错）
            Date exportDate = parseFlexibleDate(kv.get(K_EXPORT_DATE));
            if (exportDate == null) {
                result.setFileError("《" + fileName + "》进/出口日期格式错误（" + kv.get(K_EXPORT_DATE) + "）");
                return result;
            }
            data.setExportDate(exportDate);
            Date declareDate = parseFlexibleDate(kv.get(K_DECLARE_DATE));
            if (kv.get(K_DECLARE_DATE) != null && !kv.get(K_DECLARE_DATE).isEmpty() && declareDate == null) {
                result.setFileError("《" + fileName + "》申报日期格式错误（" + kv.get(K_DECLARE_DATE) + "）");
                return result;
            }
            data.setDeclareDate(declareDate);

            // 5. 文本字段直采（缺失为 null 展示 —）
            data.setUnifiedNo(blankToNull(kv.get(K_UNIFIED_NO)));
            data.setContractNo(blankToNull(kv.get(K_CONTRACT_NO)));
            data.setDistrictCustoms(blankToNull(kv.get(K_DISTRICT_CUSTOMS)));
            data.setOperateUnit(blankToNull(kv.get(K_OPERATE_UNIT)));
            // 境外收发货人优先外文，外文为空取中文（表 4-1）
            String overseas = blankToNull(kv.get(K_OVERSEAS_EN));
            if (overseas == null) {
                overseas = blankToNull(kv.get(K_OVERSEAS_CN));
            }
            data.setOverseasConsignor(overseas);
            data.setDeclareUnit(blankToNull(kv.get(K_DECLARE_UNIT)));
            // 监管方式/运输方式/征免方式/成交方式/征免性质等单一模板为海关代码（如 0110/2/1/CIF），
            // parser 原样解析，由导入装配层按海关字典归一为标准 code 入库（未命中置 null）
            data.setSuperviseMode(blankToNull(kv.get(K_SUPERVISE_MODE)));
            data.setTransportMode(blankToNull(kv.get(K_TRANSPORT_MODE)));
            data.setTransportName(blankToNull(kv.get(K_TRANSPORT_NAME)));
            data.setVoyageNo(blankToNull(kv.get(K_VOYAGE_NO)));
            data.setBillNo(blankToNull(kv.get(K_BILL_NO)));
            data.setDealMode(blankToNull(kv.get(K_DEAL_MODE)));
            data.setTradeCountry(blankToNull(kv.get(K_TRADE_COUNTRY)));
            data.setLevyType(blankToNull(kv.get(K_LEVY_TYPE)));
            data.setLoadingPort(blankToNull(kv.get(K_LOADING_PORT)));
            data.setRecordNo(blankToNull(kv.get(K_RECORD_NO)));
            data.setRemark(blankToNull(kv.get(K_REMARK)));

            // 6. 数字字段（件数/毛重/净重，非法文件级报错）
            Integer packages = parseInt(kv.get(K_PACKAGES));
            if (packages == null && notBlank(kv.get(K_PACKAGES))) {
                result.setFileError("《" + fileName + "》件数格式非法（" + kv.get(K_PACKAGES) + "）");
                return result;
            }
            data.setPackages(packages);
            data.setPackagingType(blankToNull(kv.get(K_PACKAGING_TYPE)));
            BigDecimal grossWeight = parseDecimal(kv.get(K_GROSS_WEIGHT));
            if (grossWeight == null && notBlank(kv.get(K_GROSS_WEIGHT))) {
                result.setFileError("《" + fileName + "》毛重格式非法（" + kv.get(K_GROSS_WEIGHT) + "）");
                return result;
            }
            data.setGrossWeight(grossWeight);
            BigDecimal netWeight = parseDecimal(kv.get(K_NET_WEIGHT));
            if (netWeight == null && notBlank(kv.get(K_NET_WEIGHT))) {
                result.setFileError("《" + fileName + "》净重格式非法（" + kv.get(K_NET_WEIGHT) + "）");
                return result;
            }
            data.setNetWeight(netWeight);

            // 6.1 费用三项（运费/保费/杂费数值，2026-11-09 定稿新增）：格式非法仅警示并按 0 入库（不阻断导入），
            //     未填为空展示 —；合计金额=商品行总价求和+三项费用
            data.setFreightValue(parseFeeOrWarn(kv.get(K_FREIGHT_VALUE), "运费数值", fileName, result));
            data.setInsuranceValue(parseFeeOrWarn(kv.get(K_INSURANCE_VALUE), "保费数值", fileName, result));
            data.setOtherChargeValue(parseFeeOrWarn(kv.get(K_OTHER_CHARGE_VALUE), "杂费数值", fileName, result));

            // 7. 商品明细：允许无商品行及空项号，已填字段格式非法时按文件报错。
            String itemError = parseItems(mainSheet, headerRowIdx, fmt, fileName, data, result);
            if (itemError != null) {
                result.setFileError(itemError);
                return result;
            }

            // 8. 集装箱页签（可选）：按表头名定位列，校验箱号长度
            String containerError = parseContainers(wb, fmt, fileName, data);
            if (containerError != null) {
                result.setFileError(containerError);
                return result;
            }
            data.setContainerCount(data.getContainers().size());
            result.setData(data);
            return result;
        } catch (Exception e) {
            log.error("单一导入模板解析失败, fileName={}", fileName, e);
            result.setFileError("《" + fileName + "》文件解析失败，请确认为单一窗口导出的单个导入模板");
            return result;
        }
    }

    /**
     * 费用数值解析（运费/保费/杂费）：未填返回 null（展示 —）；格式非法加警示并按 0 返回（不阻断导入）。
     */
    private static BigDecimal parseFeeOrWarn(String value, String label, String fileName, SingleParseResult result) {
        BigDecimal parsed = parseDecimal(value);
        if (parsed == null && value != null && !value.isEmpty()) {
            result.getNumberWarns().add("《" + fileName + "》" + label + "格式非法（" + value + "），按 0 计入合计金额");
            return BigDecimal.ZERO;
        }
        return parsed;
    }

    /**
     * 解析商品明细区（表头名定位列，17 个采集列），合计金额=商品行总价求和+运费/保费/杂费三项费用
     * （费用格式非法已按 0，见 parseFeeOrWarn）；返回文件级错误文案，null 表示通过。
     */
    private static String parseItems(XSSFSheet mainSheet, int headerRowIdx, DataFormatter fmt,
                                     String fileName, SingleGoodsData data, SingleParseResult result) {
        Row headerRow = mainSheet.getRow(headerRowIdx);
        Map<String, Integer> itemCols = new LinkedHashMap<>();
        for (String header : ITEM_HEADERS) {
            for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                if (header.equals(norm(fmt.formatCellValue(headerRow.getCell(c))))) {
                    itemCols.put(header, c);
                    break;
                }
            }
        }
        BigDecimal totalAmount = BigDecimal.ZERO;
        String currency = null;
        int goodsCount = 0;
        for (int r = headerRowIdx + 1; r <= mainSheet.getLastRowNum(); r++) {
            Row row = mainSheet.getRow(r);
            if (row == null || isBlankRow(row, fmt)) {
                continue;
            }
            SingleItem item = new SingleItem();
            String lineNoText = cellAt(row, itemCols.get("项号"), fmt);
            if (!lineNoText.isEmpty()) {
                Integer lineNo = parseInt(lineNoText);
                if (lineNo == null || lineNo <= 0) {
                    return "《" + fileName + "》第 " + (r + 1) + " 行商品项号必须为正整数";
                }
                item.setLineNo(lineNo);
            }
            item.setGoodsCode(blankToNull(cellAt(row, itemCols.get("商品编号"), fmt)));
            item.setGoodsName(blankToNull(cellAt(row, itemCols.get("商品名称"), fmt)));
            item.setSpecModel(blankToNull(cellAt(row, itemCols.get("规格型号"), fmt)));
            BigDecimal qty = parseDecimal(cellAt(row, itemCols.get("成交数量"), fmt));
            BigDecimal unitPrice = parseDecimal(cellAt(row, itemCols.get("单价"), fmt));
            BigDecimal totalPrice = parseDecimal(cellAt(row, itemCols.get("总价"), fmt));
            if ((qty == null && notBlank(cellAt(row, itemCols.get("成交数量"), fmt)))
                    || (unitPrice == null && notBlank(cellAt(row, itemCols.get("单价"), fmt)))
                    || (totalPrice == null && notBlank(cellAt(row, itemCols.get("总价"), fmt)))) {
                return "《" + fileName + "》第 " + (r + 1) + " 行商品成交数量/单价/总价格式非法";
            }
            item.setQty(qty);
            item.setUnit(blankToNull(cellAt(row, itemCols.get("成交计量单位"), fmt)));
            item.setUnitPrice(unitPrice);
            item.setTotalPrice(totalPrice);
            item.setCurrency(blankToNull(cellAt(row, itemCols.get("币制"), fmt)));
            item.setLegalQty(parseDecimal(cellAt(row, itemCols.get("法定第一数量"), fmt)));
            item.setLegalUnit(blankToNull(cellAt(row, itemCols.get("法定第一计量单位"), fmt)));
            // 法定第二数量：格式非法仅警示并按 0 入库（不阻断该行/该文件，2026-11-09 定稿）
            String legalSecondQtyText = cellAt(row, itemCols.get("法定第二数量"), fmt);
            BigDecimal legalSecondQty = parseDecimal(legalSecondQtyText);
            if (legalSecondQty == null && notBlank(legalSecondQtyText)) {
                result.getNumberWarns().add("《" + fileName + "》第 " + (r + 1) + " 行法定第二数量格式非法（"
                        + legalSecondQtyText + "），按 0 入库");
                legalSecondQty = BigDecimal.ZERO;
            }
            item.setLegalSecondQty(legalSecondQty);
            item.setLegalSecondUnit(blankToNull(cellAt(row, itemCols.get("法定第二计量单位"), fmt)));
            item.setLevyMode(blankToNull(cellAt(row, itemCols.get("征免方式"), fmt)));
            item.setDestCountry(blankToNull(cellAt(row, itemCols.get("最终目的国（地区）"), fmt)));
            item.setOriginCountry(blankToNull(cellAt(row, itemCols.get("原产国（地区）"), fmt)));
            item.setDomesticSource(blankToNull(cellAt(row, itemCols.get("境内目的地/境内货源地"), fmt)));
            data.getItems().add(item);
            goodsCount++;
            if (totalPrice != null) {
                totalAmount = totalAmount.add(totalPrice);
            }
            if (currency == null && notBlank(item.getCurrency())) {
                currency = item.getCurrency();
            }
        }
        data.setGoodsCount(goodsCount);
        // 合计金额=商品行总价求和+运费数值+保费数值+杂费数值（费用非法已按 0，未填为 null 按 0 计）
        BigDecimal total = totalAmount
                .add(data.getFreightValue() == null ? BigDecimal.ZERO : data.getFreightValue())
                .add(data.getInsuranceValue() == null ? BigDecimal.ZERO : data.getInsuranceValue())
                .add(data.getOtherChargeValue() == null ? BigDecimal.ZERO : data.getOtherChargeValue());
        data.setTotalAmount(total);
        data.setCurrency(currency);
        return null;
    }

    /**
     * 解析集装箱页签（可选，缺页签视为无集装箱）：按表头名定位列，校验箱号长度；
     * 返回文件级错误文案，null 表示通过。
     */
    private static String parseContainers(XSSFWorkbook wb, DataFormatter fmt,
                                          String fileName, SingleGoodsData data) {
        XSSFSheet containerSheet = findSheet(wb, CONTAINER_SHEET_KEY);
        if (containerSheet == null) {
            data.setContainerCount(0);
            return null;
        }
        int boxHeaderIdx = -1;
        Map<String, Integer> boxCols = new LinkedHashMap<>();
        for (int r = 0; r <= containerSheet.getLastRowNum(); r++) {
            Row row = containerSheet.getRow(r);
            if (row == null) {
                continue;
            }
            for (int c = 0; c < row.getLastCellNum(); c++) {
                String head = norm(fmt.formatCellValue(row.getCell(c)));
                if (!head.isEmpty()) {
                    boxCols.putIfAbsent(head, c);
                }
            }
            if (boxCols.containsKey("集装箱号")) {
                boxHeaderIdx = r;
                break;
            }
            boxCols.clear();
        }
        if (boxHeaderIdx < 0) {
            data.setContainerCount(0);
            return null;
        }
        Integer boxNoCol = boxCols.get("集装箱号");
        for (int r = boxHeaderIdx + 1; r <= containerSheet.getLastRowNum(); r++) {
            Row row = containerSheet.getRow(r);
            if (row == null || isBlankRow(row, fmt)) {
                continue;
            }
            String boxNo = fmt.formatCellValue(row.getCell(boxNoCol)).trim();
            if (boxNo.isEmpty()) {
                continue;
            }
            if (boxNo.length() > 11) {
                return "《" + fileName + "》集装箱号超长（" + boxNo + "）";
            }
            SingleContainer container = new SingleContainer();
            container.setContainerNo(boxNo);
            container.setSpec(blankToNull(cellAt(row, boxCols.get("集装箱规格"), fmt)));
            container.setWeightKg(parseDecimal(cellAt(row, boxCols.get("集装箱自重"), fmt)));
            Integer lclFlag = parseInt(cellAt(row, boxCols.get("拼箱标识"), fmt));
            container.setLclFlag(lclFlag != null && (lclFlag == 1 || lclFlag == 2) ? lclFlag : null);
            container.setItemRelation(blankToNull(cellAt(row, boxCols.get("商品项号关系"), fmt)));
            data.getContainers().add(container);
        }
        return null;
    }

    /**
     * 商品明细表头行判定：行内同时出现「项号」与「商品编号」。
     */
    private static boolean isItemHeaderRow(Row row, DataFormatter fmt) {
        boolean hasLineNo = false;
        boolean hasGoodsCode = false;
        for (int c = 0; c < row.getLastCellNum(); c++) {
            String v = norm(fmt.formatCellValue(row.getCell(c)));
            if ("项号".equals(v)) {
                hasLineNo = true;
            }
            if ("商品编号".equals(v)) {
                hasGoodsCode = true;
            }
        }
        return hasLineNo && hasGoodsCode;
    }

    /**
     * 页签查找（名称包含匹配）。
     */
    private static XSSFSheet findSheet(XSSFWorkbook wb, String keyword) {
        for (int s = 0; s < wb.getNumberOfSheets(); s++) {
            if (wb.getSheetName(s).contains(keyword)) {
                return wb.getSheetAt(s);
            }
        }
        return null;
    }

    /**
     * 双格式之外兼容纯数字 yyyyMMdd 的日期解析，非法返回 null。
     */
    private static Date parseFlexibleDate(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        for (String pattern : DATE_PATTERNS) {
            SimpleDateFormat df = new SimpleDateFormat(pattern);
            df.setLenient(false);
            try {
                return df.parse(value.trim());
            } catch (ParseException ignored) {
                // 尝试下一格式
            }
        }
        return null;
    }

    /**
     * 键名归一化：去除所有空白字符（兼容键内换行）。
     */
    private static String norm(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "");
    }

    private static String cellAt(Row row, Integer colIdx, DataFormatter fmt) {
        if (colIdx == null || colIdx < 0) {
            return "";
        }
        Cell cell = row.getCell(colIdx);
        return cell == null ? "" : fmt.formatCellValue(cell).trim();
    }

    private static boolean isBlankRow(Row row, DataFormatter fmt) {
        for (int c = 0; c < row.getLastCellNum(); c++) {
            Cell cell = row.getCell(c);
            if (cell != null && !fmt.formatCellValue(cell).trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static Integer parseInt(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal parseDecimal(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isEmpty();
    }

    private static String blankToNull(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    /**
     * 单票解析后的完整数据（键值区 + 商品明细 + 集装箱）。
     */
    @Data
    public static class SingleGoodsData {

        private String customsNo;

        private String unifiedNo;

        private String contractNo;

        private Date exportDate;

        private Date declareDate;

        private String superviseMode;

        private String transportMode;

        private String transportName;

        private String voyageNo;

        private String billNo;

        private String dealMode;

        private String tradeCountry;

        private String levyType;

        private Integer packages;

        private String packagingType;

        private BigDecimal grossWeight;

        private BigDecimal netWeight;

        private String loadingPort;

        private String recordNo;

        private String remark;

        private String declareUnit;

        private String operateUnit;

        private String overseasConsignor;

        private String districtCustoms;

        /** 进出口标志：E 出口（仅出口可导入） */
        private String ieFlag;

        private final List<SingleItem> items = new ArrayList<>();

        private final List<SingleContainer> containers = new ArrayList<>();

        /** 商品项数=商品行数（单一口径，覆盖导入时以本次为准） */
        private Integer goodsCount;

        /** 集装箱数=集装箱页签数据行数 */
        private Integer containerCount;

        /** 合计金额=商品行总价求和，无商品行 0 */
        private BigDecimal totalAmount;

        /** 币别=商品行币制去重首个 */
        private String currency;

        /** 运费数值（格式非法警示并按 0 入库，未填为空） */
        private BigDecimal freightValue;

        /** 保费数值（格式非法警示并按 0 入库，未填为空） */
        private BigDecimal insuranceValue;

        /** 杂费数值（格式非法警示并按 0 入库，未填为空） */
        private BigDecimal otherChargeValue;
    }

    /**
     * 商品明细行（4.7.3 的 14 个展示列）。
     */
    @Data
    public static class SingleItem {

        private Integer lineNo;

        private String goodsCode;

        private String goodsName;

        private String specModel;

        private BigDecimal qty;

        private String unit;

        private BigDecimal unitPrice;

        private BigDecimal totalPrice;

        private String currency;

        private BigDecimal legalQty;

        private String legalUnit;

        private String destCountry;

        private String originCountry;

        private String domesticSource;

        /** 法定第二数量（格式非法警示并按 0 入库，未填为空） */
        private BigDecimal legalSecondQty;

        /** 法定第二计量单位 */
        private String legalSecondUnit;

        /** 征免方式（商品行，区别于表头征免性质） */
        private String levyMode;
    }

    /**
     * 集装箱行（真实模板 5 列，无备注列）。
     */
    @Data
    public static class SingleContainer {

        private String containerNo;

        private String spec;

        private BigDecimal weightKg;

        /** 拼箱标识：1 整箱、2 拼箱，其他值存 null */
        private Integer lclFlag;

        private String itemRelation;
    }

    /**
     * 单文件解析结果。
     */
    @Data
    public static class SingleParseResult {

        /** 解析成功的数据；文件级失败或警示跳过时为 null */
        private SingleGoodsData data;

        /** 文件级失败文案（报关单号缺失/页签缺失/格式非法等），该文件不导入 */
        private String fileError;

        /** 警示文案（进出口标志异常跳过等），不阻断其他文件 */
        private List<String> warns = new ArrayList<>();

        /** true=仅因警示跳过（非错误），service 层计入跳过清单 */
        private boolean warnOnly;

        /** 格式非法按 0 入库的警示文案（运费/保费/杂费/法定第二数量），独立于 warns（warns 语义=跳过级警示） */
        private List<String> numberWarns = new ArrayList<>();
    }
}
