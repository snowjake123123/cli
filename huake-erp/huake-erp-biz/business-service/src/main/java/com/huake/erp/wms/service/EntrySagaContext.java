package com.huake.erp.wms.service;

import lombok.Getter;
import lombok.Setter;

/**
 * 入库单 Saga 冻结上下文，在审核或作废事务内固化单据身份，
 * 供确认完成与冲销收尾处理器重试时定位单据；不携带可变业务状态。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class EntrySagaContext {

    /**
     * 入库单 ID。
     */
    private Long entryId;

    /**
     * 入库单编号，仅用于日志定位。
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
     * 入库单业务类型（采购、生产、委外入库等）。
     */
    private Integer entryBillType;

    /**
     * 来源单据类型（采购订单等）。
     */
    private Integer sourceBillType;
}
