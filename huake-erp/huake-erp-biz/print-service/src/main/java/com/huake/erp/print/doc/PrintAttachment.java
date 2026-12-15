package com.huake.erp.print.doc;

/**
 * 单据的附件。打印数据里是 attachments 列表，用户在预览页按分组勾选，ql-print 把勾选的附件接在单据后面。
 * 不能打印的格式（Word、Excel 等）也列出来，type 为 other、没有 url：预览页灰色提示「另有 N 个文件不能打印」，
 * 免得用户以为附件漏了（用户 2026-11-04）。
 *
 * @param id        文件 ID
 * @param name      文件名
 * @param group     分组编码，例如 doc（单据附件）、product（产品关联附件）
 * @param groupName 分组名称
 * @param type      pdf / image / other（不能打印）
 * @param ext       文件扩展名（小写，例如 docx），预览页提示用
 * @param url       访问地址（与打印数据里的图片同一口径）；不能打印的为空
 * @author kian
 * @since 2026-11-03
 */
public record PrintAttachment(String id, String name, String group, String groupName, String type, String ext, String url) {
}
