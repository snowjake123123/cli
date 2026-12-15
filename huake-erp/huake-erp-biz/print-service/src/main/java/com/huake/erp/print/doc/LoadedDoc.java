package com.huake.erp.print.doc;

import java.util.List;

/**
 * 取出的一张单据：单据自己的打印数据、共用部分要用的信息、可以随单据打印的附件
 *
 * @param data        单据的打印数据（标了 @PrintDoc 的 record）
 * @param owner       共用部分要用的信息
 * @param attachments 可以随单据打印的附件（PDF、图片），没有时为空列表
 * @param <T>         打印数据类型
 * @author kian
 * @since 2026-11-02
 */
public record LoadedDoc<T extends Record>(T data, PrintOwner owner, List<PrintAttachment> attachments) {
}
