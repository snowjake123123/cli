package com.huake.erp.print.doc.change;

import com.huake.erp.print.schema.PrintField;

/**
 * 变更单（销售变更单、采购变更单共用）变更明细的一项：订单信息里改了的一个字段、产品或费用的新增 / 删除 / 某个字段的修改。
 * 类型、位置、变更项有英文版；新增、删除整行时变更前 / 后是摘要（「产品数量 10 · 单价 5」），英文版的项名也是英文
 *
 * @param kind      变更类型（修改 / 新增 / 删除）
 * @param kindEn    变更类型（英文）
 * @param section   变更位置（订单信息 / 产品 / 费用）
 * @param sectionEn 变更位置（英文）
 * @param target    变更对象（产品是「编码 名称」，费用是费用名称，订单信息为空）
 * @param targetEn  变更对象（英文）
 * @param field     变更项（字段名；新增、删除整行时为「整行」）
 * @param fieldEn   变更项（英文）
 * @param before    变更前
 * @param beforeEn  变更前（英文）
 * @param after     变更后
 * @param afterEn   变更后（英文）
 * @author kian
 * @since 2026-11-06
 */
public record ChangeItem(
        @PrintField(name = "变更类型", nameEn = "Type", en = true) String kind,
        String kindEn,
        @PrintField(name = "变更位置", nameEn = "Section", en = true) String section,
        String sectionEn,
        @PrintField(name = "变更对象", nameEn = "Item", en = true) String target,
        String targetEn,
        @PrintField(name = "变更项", nameEn = "Field", en = true) String field,
        String fieldEn,
        @PrintField(name = "变更前", nameEn = "Before", en = true) String before,
        String beforeEn,
        @PrintField(name = "变更后", nameEn = "After", en = true) String after,
        String afterEn) {
}
