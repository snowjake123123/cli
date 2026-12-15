package com.huake.erp.product.service.imports;

import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.product.enums.PdBarcodeSymbologyEnum;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 单元格格式校验与旧「|」写法的拆分（DES-0005 第 5.1、9 节）。只看文件本身，不查库。
 *
 * @author kian
 * @since 2026-11-30
 */
public final class PdImportRowRules {

    private static final String PIPE = "|";
    private static final int MAX_DECIMALS = 6;
    /**
     * 「|」写法只拆供货商编码、厂家货号、生产周期；同一行再填这些新列就分不清属于哪个供货商
     */
    private static final Set<PdImportColumn> NOT_ALLOWED_WITH_PIPE = EnumSet.of(PdImportColumn.SUPPLIER_NAME,
            PdImportColumn.PURCHASE_PRICE, PdImportColumn.MIN_PURCHASE_QTY, PdImportColumn.SUPPLIER_REMARK,
            PdImportColumn.MAIN_BARCODE, PdImportColumn.OTHER_BARCODES);

    private PdImportRowRules() {
    }

    /**
     * 拆分旧写法：供货商编码「A|B」、厂家货号「a|b」、生产周期「x|y」拆成每个供货商一行
     *
     * @param rows   读到的行
     * @param issues 错误
     * @return 拆分后的行（行号不变）
     */
    public static List<PdImportRow> expandPipes(List<PdImportRow> rows, PdImportIssues issues) {
        List<PdImportRow> result = new ArrayList<>(rows.size());
        for (PdImportRow row : rows) {
            String codes = row.get(PdImportColumn.SUPPLIER_CODE);
            if (codes == null || !codes.contains(PIPE)) {
                result.add(row);
                continue;
            }
            String[] suppliers = codes.split("\\|", -1);
            if (NOT_ALLOWED_WITH_PIPE.stream().anyMatch(row::has)) {
                issues.error(row.getRowNumber(), ImportConstants.PD_IMPORT_SUPPLIER_PIPE_NEW_COLUMNS);
            } else if (Stream.of(suppliers).anyMatch(String::isBlank)) {
                issues.error(row.getRowNumber(), ImportConstants.SUPPLIER_PIPE_HAS_NULL);
            } else if (!samePipeCount(row, PdImportColumn.MANUFACTURER_NO, suppliers.length)
                    || !samePipeCount(row, PdImportColumn.PRODUCTION_CYCLE, suppliers.length)) {
                issues.error(row.getRowNumber(), ImportConstants.SUPPLIER_PIPE_COUNT_MISMATCH);
            } else {
                result.addAll(split(row, suppliers));
                continue;
            }
            result.add(row);
        }
        return result;
    }

    private static boolean samePipeCount(PdImportRow row, PdImportColumn column, int parts) {
        return !row.has(column) || row.get(column).split("\\|", -1).length == parts;
    }

    private static List<PdImportRow> split(PdImportRow row, String[] suppliers) {
        String[] manufacturerNos = parts(row.get(PdImportColumn.MANUFACTURER_NO), suppliers.length);
        String[] productionCycles = parts(row.get(PdImportColumn.PRODUCTION_CYCLE), suppliers.length);
        List<PdImportRow> result = new ArrayList<>(suppliers.length);
        for (int i = 0; i < suppliers.length; i++) {
            PdImportRow copy = row.copy();
            copy.set(PdImportColumn.SUPPLIER_CODE, suppliers[i]);
            copy.set(PdImportColumn.MANUFACTURER_NO, manufacturerNos[i]);
            copy.set(PdImportColumn.PRODUCTION_CYCLE, productionCycles[i]);
            result.add(copy);
        }
        return result;
    }

    private static String[] parts(String text, int count) {
        return text == null ? new String[count] : text.split("\\|", -1);
    }

    /**
     * 单元格格式：长度、数字、重量单位、条码
     *
     * @param row    行
     * @param issues 错误
     */
    public static void checkCells(PdImportRow row, PdImportIssues issues) {
        row.getValues().forEach((column, value) -> {
            if (column.getMaxLength() > 0 && value.length() > column.getMaxLength()) {
                issues.error(row.getRowNumber(), ImportConstants.FIELD_LENGTH_EXCEED_MAX, column.getHeader(),
                        column.getMaxLength());
            } else if (column.isNumeric() && !isNumber(value)) {
                issues.error(row.getRowNumber(), ImportConstants.PD_IMPORT_NUMBER_INVALID, column.getHeader());
            }
        });
        if (PdImportPackages.weightUnit(row.get(PdImportColumn.WEIGHT_UNIT)).isEmpty()) {
            issues.error(row.getRowNumber(), ImportConstants.PD_IMPORT_WEIGHT_UNIT);
        }
        Stream.concat(Stream.ofNullable(row.get(PdImportColumn.MAIN_BARCODE)),
                        PdImportMerger.splitBarcodes(row.get(PdImportColumn.OTHER_BARCODES)).stream())
                .filter(barcode -> !PdBarcodeSymbologyEnum.infer(barcode).accepts(barcode))
                .forEach(barcode -> issues.error(row.getRowNumber(), ImportConstants.PD_IMPORT_BARCODE_INVALID, barcode));
    }

    /**
     * 合并后的产品：新产品的必填（已有产品空着的列不改，不要求必填）、包装单位与内装数量成对
     *
     * @param product 合并后的产品（已识别是否已有）
     * @param issues  错误
     */
    public static void checkProduct(PdImportProduct product, PdImportIssues issues) {
        PdImportColumn.REQUIRED.stream().filter(c -> product.isNew() && !product.has(c))
                .forEach(c -> issues.error(product.getFirstRow(), ImportConstants.PD_IMPORT_REQUIRED, c.getHeader()));
        for (PdImportPackages.PackColumns pack : PdImportPackages.PACKS) {
            boolean hasUnit = product.has(pack.unit());
            boolean hasCount = product.has(pack.count());
            boolean positive = hasCount && isNumber(product.get(pack.count()))
                    && PdImportPackages.number(product.get(pack.count())).signum() > 0;
            boolean otherFilled = Stream.of(pack.length(), pack.width(), pack.height(), pack.grossWeight())
                    .anyMatch(product::has);
            if (hasUnit != hasCount || (hasCount && !positive) || (!hasUnit && otherFilled)) {
                issues.error(product.getFirstRow(), ImportConstants.PD_IMPORT_PACKAGE_PAIR, pack.index());
            }
        }
    }

    /**
     * 大于等于 0、最多 6 位小数的数字
     *
     * @param text 文本
     * @return 是否合法
     */
    static boolean isNumber(String text) {
        try {
            BigDecimal number = new BigDecimal(text.strip());
            return number.signum() >= 0 && Math.max(number.stripTrailingZeros().scale(), 0) <= MAX_DECIMALS;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
