package com.huake.erp.print.doc.purchase;

import com.huake.erp.print.common.PackInfo;
import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;
import com.huake.erp.print.schema.PrintGroup;

import java.math.BigDecimal;

/**
 * 采购订单的一行产品（字段名按采购订单详情页「产品信息」的列名；赠品另起一行，单价、金额为 0）
 *
 * @param no             行号
 * @param image          缩略图
 * @param productCode    产品编码
 * @param productName    产品名称
 * @param productNameEn  产品名称（英文；没填时同中文）
 * @param model          产品型号
 * @param modelEn        产品型号（英文；没填时同中文）
 * @param spec           产品规格
 * @param specEn         产品规格（英文；没填时同中文）
 * @param brand          品牌
 * @param brandEn        品牌（英文；没填时同中文）
 * @param manufacturerNo 厂家货号
 * @param productType    产品类型（标准品 / 赠品）
 * @param productTypeEn  产品类型（英文；没填时同中文）
 * @param unit           计量单位
 * @param unitEn         计量单位（英文；没填时同中文）
 * @param unitSymbol 计量单位符号（例如 pcs）
 * @param qty            采购数量
 * @param price          单价
 * @param amount         订单金额
 * @param taxRate        增值税率（%）
 * @param deliveryCycle  交货周期（天）
 * @param packageMode    包装方式
 * @param packageModeEn  包装方式（英文；没填时同中文）
 * @param pcsPerCarton   内装数量
 * @param packageUnit    包装单位
 * @param cartons        包装件数
 * @param grossWeight    总毛重（整行 = 包装件数 × 包装毛重）
 * @param volume         总体积（整行 = 包装件数 × 单位体积）
 * @param length 箱长（包装尺寸，cm）
 * @param width  箱宽（cm）
 * @param height 箱高（cm）
 * @param pack   包装信息（单位毛重、包装毛重等，与详情页「包装信息」一致；用户 2026-12-10）
 * @param remark         备注
 * @author kian
 * @since 2026-11-04
 */
public record PurchaseOrderLine(
        @PrintField(name = "行号", nameEn = "No.", type = FieldType.NUMBER) Integer no,
        @PrintField(name = "缩略图", nameEn = "Photo", type = FieldType.IMAGE) String image,
        @PrintField(name = "产品编码", nameEn = "Item No.") String productCode,
        @PrintField(name = "产品名称", nameEn = "Description", en = true) String productName,
        String productNameEn,
        @PrintField(name = "产品型号", nameEn = "Model", en = true) String model,
        String modelEn,
        @PrintField(name = "产品规格", nameEn = "Specification", en = true) String spec,
        String specEn,
        @PrintField(name = "品牌", nameEn = "Brand", en = true) String brand,
        String brandEn,
        @PrintField(name = "厂家货号", nameEn = "Supplier Item No.") String manufacturerNo,
        @PrintField(name = "产品类型", nameEn = "Type", en = true) String productType,
        String productTypeEn,
        @PrintField(name = "计量单位", nameEn = "Unit", en = true) String unit,
        String unitEn,
        @PrintField(name = "计量单位符号", nameEn = "Unit Symbol") String unitSymbol,
        @PrintField(name = "采购数量", nameEn = "Qty", type = FieldType.NUMBER, sum = true) BigDecimal qty,
        @PrintField(name = "单价", nameEn = "Unit Price", type = FieldType.MONEY) BigDecimal price,
        @PrintField(name = "订单金额", nameEn = "Amount", type = FieldType.MONEY, sum = true, guard = "orderProducts.orderPrice") BigDecimal amount,
        @PrintField(name = "增值税率", nameEn = "VAT %", type = FieldType.NUMBER) BigDecimal taxRate,
        @PrintField(name = "交货周期", nameEn = "Lead Time (Days)", type = FieldType.NUMBER) Integer deliveryCycle,
        @PrintField(name = "包装方式", nameEn = "Packing", en = true) String packageMode,
        String packageModeEn,
        @PrintField(name = "内装数量", nameEn = "Qty / CTN", type = FieldType.NUMBER) BigDecimal pcsPerCarton,
        @PrintField(name = "包装单位", nameEn = "Package Unit") String packageUnit,
        @PrintField(name = "包装件数", nameEn = "Cartons", type = FieldType.NUMBER, sum = true) Integer cartons,
        @PrintField(name = "总毛重", nameEn = "Total G.W.", type = FieldType.NUMBER, sum = true) BigDecimal grossWeight,
        @PrintField(name = "总体积", nameEn = "Total Volume", type = FieldType.NUMBER, sum = true) BigDecimal volume,
        @PrintField(name = "箱长", nameEn = "L", type = FieldType.NUMBER) BigDecimal length,
        @PrintField(name = "箱宽", nameEn = "W", type = FieldType.NUMBER) BigDecimal width,
        @PrintField(name = "箱高", nameEn = "H", type = FieldType.NUMBER) BigDecimal height,
        @PrintGroup(name = "包装信息", nameEn = "Packing Info") PackInfo pack,
        @PrintField(name = "备注", nameEn = "Remarks") String remark) {
}
