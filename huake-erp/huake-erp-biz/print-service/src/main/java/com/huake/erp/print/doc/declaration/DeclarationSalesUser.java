package com.huake.erp.print.doc.declaration;

import com.huake.erp.print.schema.PrintField;

/**
 * 报关单证选择唛头对应的销售订单的制单人
 *
 * @param name   销售制单人
 * @param nameEn 销售制单人（英文；没填时同中文）
 * @param phone  工作电话
 * @param email  专用邮箱
 * @author kian
 * @since 2026-11-18
 */
public record DeclarationSalesUser(
        @PrintField(name = "销售制单人", nameEn = "Sales", en = true) String name,
        String nameEn,
        @PrintField(name = "销售制单人-工作电话", nameEn = "Sales Tel") String phone,
        @PrintField(name = "销售制单人-专用邮箱", nameEn = "Sales Email") String email) {
}
