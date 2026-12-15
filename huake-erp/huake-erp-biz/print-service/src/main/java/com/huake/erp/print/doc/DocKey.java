package com.huake.erp.print.doc;

import com.huake.erp.print.schema.PrintDoc;

/**
 * 打印单据的身份：单据编码（模板、权限快照里的 docCode）和数据根键。
 * 一般由打印数据类型上的 {@link PrintDoc} 给出；几张单据共用同一个打印数据类型时（例如仓储的各种出入库单），
 * 由各自的取数器覆盖 {@link PrintLoader#docKey()} 给出（2026-11-07）。
 *
 * @param code 单据编码
 * @param key  数据根键（字段路径的第一段）
 * @author kian
 * @since 2026-11-07
 */
public record DocKey(String code, String key) {

    /**
     * 从打印数据类型上的 {@link PrintDoc} 取
     *
     * @param type 打印数据类型
     * @return 单据身份
     */
    public static DocKey of(Class<? extends Record> type) {
        PrintDoc doc = type.getAnnotation(PrintDoc.class);
        if (doc == null) {
            throw new IllegalStateException(type.getName() + " 没有标 @PrintDoc，几张单据共用时取数器要覆盖 docKey()");
        }
        return new DocKey(doc.code(), doc.key());
    }
}
