package com.huake.erp.pm.service.wms;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 冲销出库成本结转 Saga 上下文，在作废事务内按 WMS 当前净出库事实固化，
 * 供生产领料、委外发料等冲销链路共用；重试不重新读取 WMS。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class ReverseOutboundCostSagaContext {

    /**
     * 业务单据 ID，仅用于日志定位。
     */
    private Long billId;

    /**
     * 业务单据编号，仅用于日志定位。
     */
    private String billCode;

    /**
     * 租户 ID。
     */
    private Long tenantId;

    /**
     * 组织 ID。
     */
    private Long orgId;

    /**
     * 成本事件业务来源单据类型。
     */
    private Integer businessSourceType;

    /**
     * 冲销出库成本期望行。
     */
    private List<ReverseOutboundCostLineContext> costLines;
}
