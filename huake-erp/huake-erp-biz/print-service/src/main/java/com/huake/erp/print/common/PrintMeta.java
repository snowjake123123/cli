package com.huake.erp.print.common;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

/**
 * 打印信息
 *
 * @param printedBy   打印人
 * @param printedByEn 打印人英文名（没填时同中文）
 * @param printedAt   打印时间（yyyy-MM-dd HH:mm）
 * @author kian
 * @since 2026-11-02
 */
public record PrintMeta(
        @PrintField(name = "打印人", nameEn = "Printed by", en = true) String printedBy,
        String printedByEn,
        @PrintField(name = "打印时间", nameEn = "Printed", type = FieldType.DATE) String printedAt) {
}
