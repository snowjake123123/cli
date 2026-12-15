package com.huake.erp.wms.internal.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * ERP 入库远程确认结果。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class EntryConfirmResult {

    /**
     * WMS 本次库存写操作号。
     */
    private String operationId;

    /**
     * 兼容返回字段；成本业务生效时间以 actualReceiptBatchQuery 的 WMS 事实为准。
     */
    private LocalDateTime effectiveAt;

    /**
     * ERP 入库产品行对应的系统批次号。
     */
    private Map<Long, String> systemBatchNos;
}
