package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.api.dto.ShipmentConfirmReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;

import java.util.List;

/**
 * 普通仓销售出库的整单派发计划。
 *
 * @param requests 动作 9 按销售订单拆分的冻结报文（普通单 1 条，合并单 N 条）
 * @param context 成本结转和最终状态固化上下文
 * @author 杨海生
 * @since 2026-08-25
 */
public record InvoiceOutboundShipmentPlan(
        List<WarehouseOperationReqDto<ShipmentConfirmReqDto>> requests,
        InvoiceOutboundSagaContext context) {
}
