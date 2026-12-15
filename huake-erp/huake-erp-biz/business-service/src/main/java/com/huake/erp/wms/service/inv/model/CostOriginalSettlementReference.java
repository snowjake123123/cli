package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 退货、退料或冲销使用的原成本结转引用。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostOriginalSettlementReference {

    /** 原 WMS 实际出库库存明细 ID。 */
    private Long originalOutboundInventoryDetailId;

    /** 原 WMS 库存变动 ID。 */
    private Long originalMovementId;

    /** 原 WMS 库存变动明细 ID。 */
    private Long originalMovementDetailId;
}
