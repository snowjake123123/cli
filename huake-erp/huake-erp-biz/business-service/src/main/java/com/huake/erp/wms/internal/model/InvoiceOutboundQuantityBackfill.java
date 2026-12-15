package com.huake.erp.wms.internal.model;

import java.util.List;

/**
 * 旧混合出运中已成功直发、但尚未累计到销售和供货计划的出库数量补记记录。
 *
 * @author 杨海生
 * @since 2026-11-12
 * @param stepId 原成功完成步骤
 * @param stepVersion 原步骤版本，补记时须校验版本未变化
 * @param rootInvoiceId 原始出运计划单ID
 * @param outboundBillId 原已完成直发出库单
 * @param lines 已核对并保存的原来源、标品及赠品待补记数量
 */
public record InvoiceOutboundQuantityBackfill(Long stepId, Long stepVersion, Long rootInvoiceId,
                                               Long outboundBillId, List<InvoiceOutboundQuantityLine> lines) {
}
