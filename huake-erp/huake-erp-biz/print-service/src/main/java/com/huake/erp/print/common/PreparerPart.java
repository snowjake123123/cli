package com.huake.erp.print.common;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

/**
 * 制单人（单据上的「制单人」）
 *
 * @param name      姓名
 * @param nameEn    英文名（没填时同中文）
 * @param phone     手机
 * @param email     邮箱（主邮箱，没有时取工作邮箱）
 * @param signature 电子签名图片地址（个人设置里上传），没设置时为空
 * @author kian
 * @since 2026-11-02
 */
public record PreparerPart(
        @PrintField(name = "制单人", nameEn = "Prepared by", en = true) String name,
        String nameEn,
        @PrintField(name = "制单人电话", nameEn = "Tel") String phone,
        @PrintField(name = "制单人邮箱", nameEn = "Email") String email,
        @PrintField(name = "制单人签名", nameEn = "Signature", type = FieldType.IMAGE) String signature) {
}
