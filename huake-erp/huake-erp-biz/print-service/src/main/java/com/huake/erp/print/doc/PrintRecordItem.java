package com.huake.erp.print.doc;

/**
 * 设计器里的一条真实单据（ID 用字符串，避免浏览器里长整数丢精度）
 *
 * @param id      单据 ID
 * @param code    单号
 * @param title   标题（例如客户名称）
 * @param date    单据日期 yyyy-MM-dd
 * @author kian
 * @since 2026-11-02
 */
public record PrintRecordItem(String id, String code, String title, String date) {
}
