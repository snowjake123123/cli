package com.huake.erp.wms.internal.model;

/**
 * 普通销售出运计划撤回时单据状态的不可变快照。
 *
 * @param invoiceId 出运计划单 ID
 * @param billStatus 登记时业务状态
 * @param flowState 登记时流程状态
 * @author 杨海生
 * @since 2026-08-25
 */
public record InvoiceRevokeStateSnapshot(Long invoiceId, Integer billStatus, Integer flowState) {
}
