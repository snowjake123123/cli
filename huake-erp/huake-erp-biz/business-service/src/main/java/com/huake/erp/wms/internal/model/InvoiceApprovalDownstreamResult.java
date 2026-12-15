package com.huake.erp.wms.internal.model;

/**
 * 出运计划审批生成的库存执行单据结果。
 *
 * @param packingId 拣配包装单 ID；没有普通仓出库明细时为空
 * @param outboundId 直发出库单 ID；没有直发明细时为空
 * @author 杨海生
 * @since 2026-08-25
 */
public record InvoiceApprovalDownstreamResult(Long packingId, Long outboundId) {
}
