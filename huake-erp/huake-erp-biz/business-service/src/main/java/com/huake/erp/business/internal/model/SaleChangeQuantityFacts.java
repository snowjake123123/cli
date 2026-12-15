package com.huake.erp.business.internal.model;

import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryRespDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityBackfill;
import java.util.List;

/**
 * 计算销售变更所需的供货、入库、分配和出库数据；失败重试使用原来保存的结果，不重新选择来源。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param supply ERP供货订单与入库单的产品明细
 * @param groups 已提交供货计划中按SKU及备货方式分组的数量
 * @param receipts 各入库实收明细的销售占用、有效分配及临时锁定数量
 * @param outbound 原分配的未拣、已拣及未冲销出库数量
 * @param commitments 相关销售库存占用记录，包含已出库数量
 * @param outboundBackfills 旧直发已出库成功但尚未记入ERP的数量明细；查询和计算时不写数据
 */
public record SaleChangeQuantityFacts(
        SaleChangeSupplyFacts supply,
        List<SaleChangeQuantityGroup> groups,
        List<SaleChangeReceiptFact> receipts,
        List<OutboundExecutionInventoryRespDto> outbound,
        List<InventoryCommitmentSummaryRespDto> commitments,
        List<InvoiceOutboundQuantityBackfill> outboundBackfills) {

    /**
     * 构造不含历史直发出库补记的数据，兼容现有调用和已保存的执行方案。
     *
     * @param supply ERP供货订单及入库明细
     * @param groups 各供货计划SKU及备货方式分组的数量
     * @param receipts 入库实收明细和数量
     * @param outbound 分配及出库明细和数量
     * @param commitments 销售库存占用记录，包含已出库数量
     */
    public SaleChangeQuantityFacts(SaleChangeSupplyFacts supply, List<SaleChangeQuantityGroup> groups,
                                   List<SaleChangeReceiptFact> receipts, List<OutboundExecutionInventoryRespDto> outbound,
                                   List<InventoryCommitmentSummaryRespDto> commitments) {
        this(supply, groups, receipts, outbound, commitments, List.of());
    }
}
