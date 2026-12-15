package com.huake.erp.pm.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 委外发料物料行成本快照，仅保留成本结转与回写所需字段。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class OutsourcingOutboundMaterialContext {

    /**
     * 委外出库物料行 ID。
     */
    private Long materialId;

    /**
     * 登记时业务出库成本。
     */
    private BigDecimal outboundCost;
}
