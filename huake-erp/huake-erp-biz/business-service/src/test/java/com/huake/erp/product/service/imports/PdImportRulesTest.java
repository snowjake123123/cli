package com.huake.erp.product.service.imports;

import com.alibaba.excel.EasyExcelFactory;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.util.ImportText;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.enums.PdBarcodeSymbologyEnum;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 产品导入：表头、合并、单元格校验、包装换算、插入图片定位（DES-0005 第 12 节单元测试）
 *
 * @author kian
 * @since 2026-11-30
 */
class PdImportRulesTest {

    @Test
    void headerMatchesOldAndNewTemplates() {
        assertEquals(PdImportColumn.SUPPLIER_CODE, PdImportColumn.ofHeader("供货商编码*"));
        assertEquals(PdImportColumn.SPECS_EN, PdImportColumn.ofHeader(" 英文规格* "));
        assertEquals(PdImportColumn.PURCHASE_PRICE, PdImportColumn.ofHeader("采购价（CNY）"));
        assertEquals(PdImportColumn.PACK1_GROSS_WEIGHT, PdImportColumn.ofHeader("包装毛重1(KG)"));
        assertNull(PdImportColumn.ofHeader("备用列"));
    }

    @Test
    void sameCodeRowsMergeLastValueWins() {
        PdImportIssues issues = issues();
        PdImportRow first = row(4, PdImportColumn.PD_CODE, "P-1", PdImportColumn.PD_CN_NAME, "杯子",
                PdImportColumn.SPECS_CN, "350ml", PdImportColumn.PD_EN_NAME, "cup");
        PdImportRow second = row(5, PdImportColumn.PD_CODE, "p-1", PdImportColumn.PD_EN_NAME, "mug",
                PdImportColumn.DETAIL_IMAGE, "https://a/b.jpg");
        List<PdImportProduct> products = PdImportMerger.merge(List.of(first, second), (r, c) -> false, issues);
        assertEquals(1, products.size());
        PdImportProduct product = products.get(0);
        assertEquals("mug", product.get(PdImportColumn.PD_EN_NAME));
        assertEquals("杯子", product.get(PdImportColumn.PD_CN_NAME));
        assertEquals(5, product.getSourceRows().get(PdImportColumn.DETAIL_IMAGE));
        Map<Integer, List<String>> messages = messages(issues);
        assertEquals(List.of(ImportConstants.PD_IMPORT_COLUMN_OVERRIDDEN), messages.getOrDefault(5, List.of()));
    }

    @Test
    void sameCodeDifferentIdentityRowSkipped() {
        PdImportIssues issues = issues();
        PdImportRow first = row(4, PdImportColumn.PD_CODE, "P-1", PdImportColumn.PD_CN_NAME, "杯子");
        PdImportRow conflict = row(5, PdImportColumn.PD_CODE, "P-1", PdImportColumn.PD_CN_NAME, "盘子",
                PdImportColumn.PD_EN_NAME, "plate");
        PdImportRow fullWidth = row(6, PdImportColumn.PD_CODE, "P-1", PdImportColumn.PD_CN_NAME, "杯子 ");
        List<PdImportProduct> products = PdImportMerger.merge(List.of(first, conflict, fullWidth), (r, c) -> false, issues);
        assertEquals(1, products.size());
        assertNull(products.get(0).get(PdImportColumn.PD_EN_NAME));
        Map<Integer, List<String>> messages = messages(issues);
        assertEquals(List.of(ImportConstants.PD_IMPORT_ROW_IDENTITY_SKIPPED), messages.getOrDefault(5, List.of()));
        assertTrue(messages.getOrDefault(6, List.of()).isEmpty());
    }

    @Test
    void uncodedRowSameAsCodedProductIsNotMerged() {
        PdImportIssues issues = issues();
        PdImportRow coded = row(4, PdImportColumn.PD_CODE, "P-1", PdImportColumn.PD_CN_NAME, "杯子", PdImportColumn.SPECS_CN, "大");
        PdImportRow uncoded = row(5, PdImportColumn.PD_CN_NAME, "杯子", PdImportColumn.SPECS_CN, "大");
        PdImportRow uncodedAgain = row(6, PdImportColumn.PD_CN_NAME, "杯子", PdImportColumn.SPECS_CN, "大",
                PdImportColumn.PD_REMARK, "备注");
        List<PdImportProduct> products = PdImportMerger.merge(List.of(coded, uncoded, uncodedAgain), (r, c) -> false, issues);
        assertEquals(2, products.size());
        assertEquals("备注", products.get(1).get(PdImportColumn.PD_REMARK));
        Map<Integer, List<String>> messages = messages(issues);
        assertEquals(List.of(ImportConstants.PD_IMPORT_NOT_MERGED_WITHOUT_CODE), messages.getOrDefault(5, List.of()));
    }

    @Test
    void suppliersMergedAndBarcodesCollected() {
        PdImportIssues issues = issues();
        BpSupplierArchivesBase supplierA = supplier(1L);
        BpSupplierArchivesBase supplierB = supplier(2L);
        PdImportRow r4 = row(4, PdImportColumn.PD_CODE, "P-1", PdImportColumn.MAIN_BARCODE, "6901234567892",
                PdImportColumn.PURCHASE_PRICE, "10");
        r4.setSupplier(supplierA);
        PdImportRow r5 = row(5, PdImportColumn.PD_CODE, "P-1", PdImportColumn.OTHER_BARCODES, "A1, A2；6901234567892");
        r5.setSupplier(supplierA);
        PdImportRow r6 = row(6, PdImportColumn.PD_CODE, "P-1", PdImportColumn.PURCHASE_PRICE, "9");
        r6.setSupplier(supplierB);
        PdImportRow r7 = row(7, PdImportColumn.PD_CODE, "P-1", PdImportColumn.MIN_PURCHASE_QTY, "100",
                PdImportColumn.MANUFACTURER_NO, "X");
        PdImportProduct product = PdImportMerger.merge(List.of(r4, r5, r6, r7), (r, c) -> false, issues).get(0);
        assertEquals(2, product.getSuppliers().size());
        PdImportProduct.Supplier a = product.getSuppliers().get(1L);
        assertEquals(List.of("6901234567892", "A1", "A2"), a.allBarcodes());
        assertEquals("10", a.get(PdImportColumn.PURCHASE_PRICE));
        assertEquals("100", product.getMinPurchaseQtyWithoutSupplier());
        Map<Integer, List<String>> messages = messages(issues);
        assertEquals(List.of(ImportConstants.PD_IMPORT_NO_SUPPLIER_DROPPED), messages.getOrDefault(7, List.of()));
    }

    @Test
    void laterMainBarcodeReplacesEarlierWithWarning() {
        PdImportIssues issues = issues();
        BpSupplierArchivesBase supplierA = supplier(1L);
        PdImportRow r4 = row(4, PdImportColumn.PD_CODE, "P-1", PdImportColumn.MAIN_BARCODE, "6901234567892");
        r4.setSupplier(supplierA);
        PdImportRow r5 = row(5, PdImportColumn.PD_CODE, "P-1", PdImportColumn.MAIN_BARCODE, "ABC-1");
        r5.setSupplier(supplierA);
        PdImportProduct.Supplier merged = PdImportMerger.merge(List.of(r4, r5), (r, c) -> false, issues).get(0)
                .getSuppliers().get(1L);
        assertEquals(List.of("ABC-1"), merged.allBarcodes());
        assertEquals(List.of(ImportConstants.PD_IMPORT_COLUMN_OVERRIDDEN), messages(issues).getOrDefault(5, List.of()));
    }

    @Test
    void pipeRowsExpandedOrRejected() {
        PdImportIssues issues = issues();
        PdImportRow old = row(4, PdImportColumn.SUPPLIER_CODE, "S1|S2", PdImportColumn.MANUFACTURER_NO, "m1|m2");
        PdImportRow mixed = row(5, PdImportColumn.SUPPLIER_CODE, "S1|S2", PdImportColumn.PURCHASE_PRICE, "1");
        PdImportRow mismatch = row(6, PdImportColumn.SUPPLIER_CODE, "S1|S2", PdImportColumn.PRODUCTION_CYCLE, "7");
        List<PdImportRow> rows = PdImportRowRules.expandPipes(List.of(old, mixed, mismatch), issues);
        assertEquals(4, rows.size());
        assertEquals("S2", rows.get(1).get(PdImportColumn.SUPPLIER_CODE));
        assertEquals("m2", rows.get(1).get(PdImportColumn.MANUFACTURER_NO));
        Map<Integer, List<String>> messages = messages(issues);
        assertEquals(List.of(ImportConstants.PD_IMPORT_SUPPLIER_PIPE_NEW_COLUMNS), messages.getOrDefault(5, List.of()));
        assertEquals(List.of(ImportConstants.SUPPLIER_PIPE_COUNT_MISMATCH), messages.getOrDefault(6, List.of()));
    }

    @Test
    void cellFormatChecked() {
        PdImportIssues issues = issues();
        PdImportRowRules.checkCells(row(4, PdImportColumn.PURCHASE_PRICE, "12.1234567", PdImportColumn.WEIGHT_UNIT, "lb",
                PdImportColumn.MAIN_BARCODE, "6901234567891", PdImportColumn.UNIT_LENGTH, "-1"), issues);
        Map<Integer, List<String>> messages = messages(issues);
        assertEquals(4, messages.getOrDefault(4, List.of()).size());
        PdImportIssues ok = issues();
        PdImportRowRules.checkCells(row(4, PdImportColumn.PURCHASE_PRICE, "12.50", PdImportColumn.WEIGHT_UNIT, "G",
                PdImportColumn.MAIN_BARCODE, "6901234567892", PdImportColumn.OTHER_BARCODES, "ABC-001"), ok);
        assertFalse(ok.hasError());
    }

    @Test
    void barcodeSymbologyInferredAndChecked() {
        assertEquals(PdBarcodeSymbologyEnum.EAN13, PdBarcodeSymbologyEnum.infer("6901234567892"));
        assertEquals(PdBarcodeSymbologyEnum.ITF14, PdBarcodeSymbologyEnum.infer("16901234567899"));
        assertEquals(PdBarcodeSymbologyEnum.CODE128, PdBarcodeSymbologyEnum.infer("690123456789"));
        assertTrue(PdBarcodeSymbologyEnum.EAN13.accepts("6901234567892"));
        assertFalse(PdBarcodeSymbologyEnum.EAN13.accepts("6901234567891"));
        assertTrue(PdBarcodeSymbologyEnum.ITF14.accepts("16901234567899"));
        assertFalse(PdBarcodeSymbologyEnum.CODE128.accepts("条码"));
    }

    @Test
    void packageRequiresUnitAndCountTogether() {
        PdImportIssues issues = issues();
        PdImportProduct product = product(PdImportColumn.PD_CN_NAME, "杯子", PdImportColumn.SPECS_CN, "大",
                PdImportColumn.METER_UNIT, "个", PdImportColumn.PACK1_UNIT, "箱", PdImportColumn.PACK2_COUNT, "0",
                PdImportColumn.PACK3_LENGTH, "10");
        PdImportRowRules.checkProduct(product, issues);
        Map<Integer, List<String>> messages = messages(issues);
        assertEquals(3, messages.getOrDefault(4, List.of()).size());
    }

    @Test
    void packagesBuiltFromSizes() {
        PdImportProduct product = product(PdImportColumn.METER_UNIT, "个", PdImportColumn.UNIT_LENGTH, "10",
                PdImportColumn.UNIT_WIDTH, "20", PdImportColumn.UNIT_HEIGHT, "30", PdImportColumn.UNIT_GROSS_WEIGHT, "50",
                PdImportColumn.WEIGHT_UNIT, "g", PdImportColumn.PACK1_UNIT, "箱", PdImportColumn.PACK1_COUNT, "48.0",
                PdImportColumn.PACK1_GROSS_WEIGHT, "7.6");
        List<PdPackage> packages = PdImportPackages.productPackages(product);
        assertEquals(2, packages.size());
        PdPackage unit = packages.get(0);
        assertEquals("1个", unit.getPackageModes());
        assertEquals(0, unit.getPackageCount().compareTo(BigDecimal.ONE));
        assertEquals(new BigDecimal("0.006000"), unit.getVolume());
        assertEquals("立方米", unit.getVolumeUnitName());
        assertEquals("克", unit.getGrossWeightUnit());
        assertEquals("克", unit.getPackageGrossWeightUnit());
        PdPackage box = packages.get(1);
        assertEquals("1箱48个", box.getPackageModes());
        assertEquals("千克", box.getPackageGrossWeightUnit());
        assertNull(box.getVolume());
        assertEquals(1, box.getSort());
    }

    @Test
    void overlayKeepsHandWrittenPackageText() {
        PdPackage existing = new PdPackage();
        existing.setPackageId(9L);
        existing.setPackageUnit("箱");
        existing.setPackageModes("每箱 48 个，加泡沫");
        existing.setLength(new BigDecimal("1"));
        PdPackage imported = new PdPackage();
        imported.setPackageUnit("箱");
        imported.setPackageModes("1箱48个");
        imported.setWidth(new BigDecimal("2"));
        assertTrue(PdImportPackages.sameUnit(existing, imported));
        PdImportPackages.overlay(existing, imported);
        assertEquals("每箱 48 个，加泡沫", existing.getPackageModes());
        assertEquals(new BigDecimal("1"), existing.getLength());
        assertEquals(new BigDecimal("2"), existing.getWidth());
        assertEquals(9L, existing.getPackageId());
    }

    @Test
    void remarkAppendedOnceAndTruncated() {
        assertEquals("原备注\n最小起订量：50", ImportText.append("原备注", "最小起订量：50", 512));
        assertEquals("原备注\n最小起订量：50", ImportText.append("原备注\n最小起订量：50", "最小起订量：50", 512));
        assertEquals("abcde", ImportText.append(null, "abcdefgh", 5));
        assertEquals(ImportText.matchKey("ＡＢＣ（中山）"), ImportText.matchKey(" abc(中山)"));
    }

    @Test
    void numericCellsReadAsTypedText() throws Exception {
        Path xlsx = Path.of(getClass().getResource("/product-import/numeric-cells.xlsx").toURI());
        PdImportReadListener sheet = new PdImportReadListener();
        EasyExcelFactory.read(xlsx.toFile(), sheet).sheet(0).headRowNumber(PdImportReadListener.HEAD_ROW_NUMBER).doRead();
        assertEquals(7, sheet.getHeaderCount());
        assertEquals(List.of(4, 6), sheet.getRows().stream().map(PdImportRow::getRowNumber).toList());
        PdImportRow row = sheet.getRows().get(0);
        assertEquals("6901234567892", row.get(PdImportColumn.MAIN_BARCODE));
        assertEquals("123456789012", row.get(PdImportColumn.PD_CODE));
        assertEquals("3.3", row.get(PdImportColumn.PURCHASE_PRICE));
        assertEquals("13", row.get(PdImportColumn.ADDED_TAX_RATE));
        assertEquals("10.5", row.get(PdImportColumn.UNIT_LENGTH));
        assertTrue(sheet.missingRequiredHeaders().containsAll(List.of("中文规格", "计量单位")));
    }

    @Test
    void floatingImagesOnFirstSheetLocated() throws Exception {
        Path xlsx = Path.of(getClass().getResource("/product-import/floating-images.xlsx").toURI());
        try (PdImportCellImages images = PdImportCellImages.open(xlsx)) {
            assertEquals(1, images.at(5, 1).size());
            assertEquals(1, images.at(6, 3).size());
            assertTrue(images.at(4, 0).isEmpty());
            List<String> cells = new ArrayList<>();
            images.forEachCell((r, c) -> cells.add(r + ":" + c));
            assertEquals(List.of("5:1", "6:3"), cells);
            try (var in = images.openImage(images.at(5, 1).get(0))) {
                assertTrue(in.readAllBytes().length > 0);
            }
        }
        assertEquals(27, PdImportCellImages.columnIndex("AB"));
        assertEquals("xl/media/image1.png", PdImportCellImages.resolve("xl/drawings/drawing1.xml", "../media/image1.png"));
    }

    private static PdImportIssues issues() {
        return new PdImportIssues(Map.of());
    }

    private static PdImportRow row(int rowNumber, Object... columnValues) {
        PdImportRow row = new PdImportRow(rowNumber);
        for (int i = 0; i < columnValues.length; i += 2) {
            row.set((PdImportColumn) columnValues[i], (String) columnValues[i + 1]);
        }
        return row;
    }

    private static PdImportProduct product(Object... columnValues) {
        PdImportIssues issues = issues();
        return PdImportMerger.merge(List.of(row(4, columnValues)), (r, c) -> false, issues).get(0);
    }

    private static BpSupplierArchivesBase supplier(Long id) {
        BpSupplierArchivesBase supplier = new BpSupplierArchivesBase();
        supplier.setSupplierId(id);
        return supplier;
    }

    /**
     * 某行的提示文案键（测试里不翻译，文案就是键）
     */
    private static Map<Integer, List<String>> messages(PdImportIssues issues) {
        List<ImportValidatorResult> results = new ArrayList<>();
        issues.drainTo(results);
        Map<Integer, List<String>> byRow = new HashMap<>();
        results.stream().filter(r -> r.getRowNumber() != null).forEach(r -> byRow.put(r.getRowNumber(),
                r.getResults().stream().map(ImportResult::getMsg).toList()));
        return byRow;
    }
}
