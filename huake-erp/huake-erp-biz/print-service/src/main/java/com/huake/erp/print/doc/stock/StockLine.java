package com.huake.erp.print.doc.stock;

import com.huake.erp.print.common.PrintEnglish;
import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 出入库单的一行产品（各单据共用，没有的项为空）
 *
 * @param no           行号
 * @param image        缩略图
 * @param productCode  产品编码
 * @param skuCode      SKU 编码
 * @param productName  产品名称
 * @param productNameEn 产品名称（英文；没填时同中文）
 * @param model        产品型号
 * @param modelEn      产品型号（英文；没填时同中文）
 * @param spec         产品规格
 * @param specEn       产品规格（英文；没填时同中文）
 * @param unit         计量单位
 * @param unitEn       计量单位（英文；没填时同中文）
 * @param warehouse    仓库
 * @param batch        批次号
 * @param supplier     供货商
 * @param orderQty     订单数量
 * @param qty          数量（入库 / 出库 / 退货数量）
 * @param price        单价
 * @param amount       金额
 * @param packageCount 每件数量
 * @param packageUnit  包装单位
 * @param packageUnitEn 包装单位（英文；没填时同中文）
 * @param cartons      件数
 * @param packing      包装方式
 * @param reason       原因（退货原因等）
 * @param remark       备注
 * @author kian
 * @since 2026-11-07
 */
public record StockLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "缩略图", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "SKU 编码", nameEn = "SKU") String skuCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "产品规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "仓库", nameEn = "Warehouse") String warehouse,
        @PrintField(name = "批次号", nameEn = "Batch No.") String batch,
        @PrintField(name = "供货商", nameEn = "Supplier") String supplier,
        @PrintField(name = "订单数量", nameEn = "Order Qty", type = FieldType.NUMBER) BigDecimal orderQty,
        @PrintField(name = "数量", nameEn = "Qty", type = FieldType.NUMBER, sum = true) BigDecimal qty,
        @PrintField(name = "单价", nameEn = "Unit Price", type = FieldType.MONEY) BigDecimal price,
        @PrintField(name = "金额", nameEn = "Amount", type = FieldType.MONEY, sum = true) BigDecimal amount,
        @PrintField(name = "每件数量", nameEn = "Qty/CTN", type = FieldType.NUMBER) BigDecimal packageCount,
        @PrintField(name = "包装单位", nameEn = "Package Unit", en = true) String packageUnit,
        String packageUnitEn,
        @PrintField(name = "件数", nameEn = "CTNs", type = FieldType.NUMBER, sum = true) BigDecimal cartons,
        @PrintField(name = "包装方式", nameEn = "Packing") String packing,
        @PrintField(name = "原因", nameEn = "Reason") String reason,
        @PrintField(name = "备注", nameEn = "Remarks") String remark) {

    /**
     * 只有中文的一行：英文由 {@link StockLoader#english} 按产品档案补上
     *
     * @param no           行号
     * @param image        缩略图
     * @param productCode  产品编码
     * @param skuCode      SKU 编码
     * @param productName  产品名称
     * @param model        产品型号
     * @param spec         产品规格
     * @param unit         计量单位
     * @param warehouse    仓库
     * @param batch        批次号
     * @param supplier     供货商
     * @param orderQty     订单数量
     * @param qty          数量
     * @param price        单价
     * @param amount       金额
     * @param packageCount 每件数量
     * @param packageUnit  包装单位
     * @param cartons      件数
     * @param packing      包装方式
     * @param reason       原因
     * @param remark       备注
     */
    @SuppressWarnings("java:S107")
    public StockLine(Integer no, String image, String productCode, String skuCode, String productName, String model, String spec, String unit,
                     String warehouse, String batch, String supplier, BigDecimal orderQty, BigDecimal qty, BigDecimal price, BigDecimal amount,
                     BigDecimal packageCount, String packageUnit, BigDecimal cartons, String packing, String reason, String remark) {
        this(no, image, productCode, skuCode, productName, productName, model, model, spec, spec, unit, unit, warehouse, batch, supplier,
                orderQty, qty, price, amount, packageCount, packageUnit, packageUnit, cartons, packing, reason, remark);
    }

    /**
     * 补上英文：产品英文名称、型号、规格、计量单位取产品档案，包装单位按计量单位英文名（没填时同中文）
     *
     * @param pd    产品档案的英文资料；没有时不变
     * @param units 计量单位中文名 → 英文名
     * @return 新的一行
     */
    public StockLine english(PrintEnglish.Product pd, Map<String, String> units) {
        String n = PrintText.en(productName, pd == null ? null : pd.name());
        String m = PrintText.en(model, pd == null ? null : pd.model());
        String sp = PrintText.en(spec, pd == null ? null : pd.spec());
        String u = PrintText.en(unit, pd != null && pd.unit() != null ? pd.unit() : units.get(unit));
        return new StockLine(no, image, productCode, skuCode, productName, n, model, m, spec, sp, unit, u, warehouse, batch,
                supplier, orderQty, qty, price, amount, packageCount, packageUnit, PrintText.en(packageUnit, units.get(packageUnit)), cartons,
                packing, reason, remark);
    }
}
