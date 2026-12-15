package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.api.dto.SalesInventoryRevokeReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;

/**
 * 普通销售出运计划整单撤回登记计划。
 *
 * @param request 已冻结的动作 40 整单请求
 * @param context 已冻结的 ERP 成本和最终撤回上下文
 * @author 杨海生
 * @since 2026-08-25
 */
public record InvoiceRevokeSagaPlan(
        WarehouseOperationReqDto<SalesInventoryRevokeReqDto> request,
        InvoiceRevokeSagaContext context) {
}
