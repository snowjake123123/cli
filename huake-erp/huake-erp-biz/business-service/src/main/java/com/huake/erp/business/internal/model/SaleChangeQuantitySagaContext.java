package com.huake.erp.business.internal.model;

/**
 * 销售数量变更任务保存的变更单ID和完整执行方案。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param changeId 本次销售变更单ID，失败重试时不替换
 * @param execution 审批通过时保存的供货及出库数据、最终数量和库存操作请求
 */
public record SaleChangeQuantitySagaContext(Long changeId, SaleChangeQuantityExecution execution) {
}
