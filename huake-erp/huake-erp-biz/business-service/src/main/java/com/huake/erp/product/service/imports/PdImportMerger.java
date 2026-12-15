package com.huake.erp.product.service.imports;

import com.huake.erp.common.util.ImportText;
import com.huake.erp.model.base.constants.ImportConstants;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * 同一产品的识别与合并（DES-0005 第 5 节）：
 * <ul>
 *   <li>有编码按编码分组，没编码按「中文名称 + 中文型号 + 中文规格」分组，比较前按数据库排序规则规范化；</li>
 *   <li>按编码分组时，名称、型号、规格以最先出现的非空值为准，填得不一样的行整行跳过；</li>
 *   <li>产品层各列非空值覆盖前面的值，同一列先后不同时以最后一行为准并提醒；</li>
 *   <li>供货商层按解析后的供货商归并，规则相同；条码主码取最后一个，其他条码取并集。</li>
 * </ul>
 *
 * @author kian
 * @since 2026-11-30
 */
public final class PdImportMerger {

    private static final String KEY_SEPARATOR = "\u0001";

    private PdImportMerger() {
    }

    /**
     * 合并
     *
     * @param rows     已拆分「|」写法、已解析供货商的行
     * @param hasImage 某行某图片列是否插了图片（行号, 列）
     * @param issues   错误与提醒
     * @return 合并后的产品，按文件里第一次出现的顺序
     */
    public static List<PdImportProduct> merge(List<PdImportRow> rows, BiPredicate<Integer, PdImportColumn> hasImage,
                                              PdImportIssues issues) {
        Map<String, List<PdImportRow>> coded = new LinkedHashMap<>();
        Map<String, List<PdImportRow>> uncoded = new LinkedHashMap<>();
        for (PdImportRow row : rows) {
            if (row.has(PdImportColumn.PD_CODE)) {
                coded.computeIfAbsent(ImportText.matchKey(row.get(PdImportColumn.PD_CODE)), k -> new ArrayList<>()).add(row);
            } else {
                uncoded.computeIfAbsent(identityKey(row.getValues()), k -> new ArrayList<>()).add(row);
            }
        }
        Map<String, Integer> codedIdentities = new LinkedHashMap<>();
        List<PdImportProduct> products = new ArrayList<>();
        for (List<PdImportRow> group : coded.values()) {
            List<PdImportRow> accepted = dropIdentityConflicts(group, issues);
            PdImportProduct product = mergeGroup(accepted, hasImage, issues);
            codedIdentities.putIfAbsent(identityKey(product.getValues()), product.getFirstRow());
            products.add(product);
        }
        for (Map.Entry<String, List<PdImportRow>> entry : uncoded.entrySet()) {
            PdImportProduct product = mergeGroup(entry.getValue(), hasImage, issues);
            Integer codedRow = codedIdentities.get(entry.getKey());
            if (codedRow != null) {
                issues.warn(product.getFirstRow(), ImportConstants.PD_IMPORT_NOT_MERGED_WITHOUT_CODE, codedRow);
            }
            products.add(product);
        }
        return products;
    }

    /**
     * 「中文名称 + 中文型号 + 中文规格」规范化后的识别键
     *
     * @param values 列值
     * @return 识别键
     */
    static String identityKey(Map<PdImportColumn, String> values) {
        return PdImportColumn.IDENTITY.stream().map(c -> ImportText.matchKey(values.get(c)))
                .collect(Collectors.joining(KEY_SEPARATOR));
    }

    private static List<PdImportRow> dropIdentityConflicts(List<PdImportRow> group, PdImportIssues issues) {
        Map<PdImportColumn, PdImportRow> firstByColumn = new EnumMap<>(PdImportColumn.class);
        List<PdImportRow> accepted = new ArrayList<>();
        for (PdImportRow row : group) {
            PdImportColumn conflict = null;
            for (PdImportColumn column : PdImportColumn.IDENTITY) {
                PdImportRow first = firstByColumn.get(column);
                if (row.has(column) && first != null
                        && !ImportText.matchKey(first.get(column)).equals(ImportText.matchKey(row.get(column)))) {
                    conflict = column;
                    issues.warn(row.getRowNumber(), ImportConstants.PD_IMPORT_ROW_IDENTITY_SKIPPED,
                            first.getRowNumber(), column.getHeader());
                    break;
                }
            }
            if (conflict == null) {
                PdImportColumn.IDENTITY.stream().filter(row::has).forEach(c -> firstByColumn.putIfAbsent(c, row));
                accepted.add(row);
            }
        }
        return accepted;
    }

    private static PdImportProduct mergeGroup(List<PdImportRow> group, BiPredicate<Integer, PdImportColumn> hasImage,
                                              PdImportIssues issues) {
        PdImportProduct product = new PdImportProduct(group.get(0).getRowNumber());
        for (PdImportRow row : group) {
            for (PdImportColumn column : PdImportColumn.values()) {
                if (column.getLevel() == PdImportColumn.Level.PRODUCT && row.has(column)) {
                    mergeValue(product.getValues(), product.getSourceRows(), column, row, issues);
                } else if (column.getLevel() == PdImportColumn.Level.IMAGE
                        && (row.has(column) || hasImage.test(row.getRowNumber(), column))) {
                    product.getSourceRows().put(column, row.getRowNumber());
                    product.getValues().compute(column, (c, old) -> row.get(c));
                }
            }
            mergeSupplierLevel(product, row, issues);
        }
        return product;
    }

    private static void mergeSupplierLevel(PdImportProduct product, PdImportRow row, PdImportIssues issues) {
        if (row.getSupplier() == null) {
            List<String> dropped = PdImportColumn.SUPPLIER_ONLY.stream().filter(row::has)
                    .map(PdImportColumn::getHeader).toList();
            // 填了供货商但没解析出来的行已经报错，不再提醒
            if (!dropped.isEmpty() && !row.hasSupplierInput()) {
                issues.warn(row.getRowNumber(), ImportConstants.PD_IMPORT_NO_SUPPLIER_DROPPED, String.join("、", dropped));
            }
            if (row.has(PdImportColumn.MIN_PURCHASE_QTY)) {
                product.setMinPurchaseQtyWithoutSupplier(row.get(PdImportColumn.MIN_PURCHASE_QTY));
            }
            return;
        }
        PdImportProduct.Supplier supplier = product.getSuppliers().computeIfAbsent(row.getSupplier().getSupplierId(),
                id -> new PdImportProduct.Supplier(row.getSupplier(), row.getRowNumber()));
        for (PdImportColumn column : PdImportColumn.values()) {
            if (column.getLevel() == PdImportColumn.Level.SUPPLIER && row.has(column)
                    && column != PdImportColumn.MAIN_BARCODE && column != PdImportColumn.OTHER_BARCODES) {
                mergeValue(supplier.getValues(), supplier.getSourceRows(), column, row, issues);
            }
        }
        if (row.has(PdImportColumn.MAIN_BARCODE)) {
            String previous = supplier.getMainBarcode();
            if (previous != null && !previous.equals(row.get(PdImportColumn.MAIN_BARCODE))) {
                issues.warn(row.getRowNumber(), ImportConstants.PD_IMPORT_COLUMN_OVERRIDDEN, PdImportColumn.MAIN_BARCODE.getHeader(),
                        supplier.getBarcodeRows().get(previous));
                supplier.getBarcodeRows().remove(previous);
            }
            supplier.setMainBarcode(row.get(PdImportColumn.MAIN_BARCODE));
            supplier.getBarcodeRows().putIfAbsent(supplier.getMainBarcode(), row.getRowNumber());
        }
        splitBarcodes(row.get(PdImportColumn.OTHER_BARCODES)).forEach(barcode -> {
            supplier.getOtherBarcodes().add(barcode);
            supplier.getBarcodeRows().putIfAbsent(barcode, row.getRowNumber());
        });
    }

    private static void mergeValue(Map<PdImportColumn, String> values, Map<PdImportColumn, Integer> sourceRows,
                                   PdImportColumn column, PdImportRow row, PdImportIssues issues) {
        String old = values.get(column);
        // 编码和名称、型号、规格是识别同一产品的依据，组内规范化后相同，取最先出现的写法
        if (old != null && (column == PdImportColumn.PD_CODE || PdImportColumn.IDENTITY.contains(column))) {
            return;
        }
        Integer oldRow = sourceRows.get(column);
        if (old != null && oldRow != null && oldRow != row.getRowNumber() && !old.equals(row.get(column))) {
            issues.warn(row.getRowNumber(), ImportConstants.PD_IMPORT_COLUMN_OVERRIDDEN, column.getHeader(), oldRow);
        }
        values.put(column, row.get(column));
        sourceRows.put(column, row.getRowNumber());
    }

    /**
     * 其他条码按逗号、分号、换行、空格分隔
     *
     * @param text 单元格文本
     * @return 条码
     */
    static List<String> splitBarcodes(String text) {
        if (text == null) {
            return List.of();
        }
        return Arrays.stream(text.split("[,，;；\\s]+")).map(String::strip).filter(s -> !s.isEmpty()).toList();
    }
}
