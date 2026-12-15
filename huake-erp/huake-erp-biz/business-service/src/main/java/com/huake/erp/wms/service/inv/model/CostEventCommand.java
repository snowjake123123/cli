package com.huake.erp.wms.service.inv.model;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 统一库存成本结转命令。
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Getter
@Setter
public class CostEventCommand {

    /** 成本事件类型。 */
    private CostEventType eventType;

    /** WMS 首次库存操作号。 */
    private String operationId;

    /**
     * 参与本次事件事实聚合的全部 WMS 操作号；跨销售订单合并单按订单拆分为多个出库操作、
     * 但成本按整单一次结转时填写。缺省视为仅 {@link #operationId} 单操作号。
     */
    private List<String> factOperationIds;

    /**
     * 可选业务时间；成本入库时以 WMS 实际事实返回的时间为最终权威值。
     */
    private LocalDateTime effectiveAt;

    /** ERP 预期产品行和成功数量。 */
    private List<CostExpectedLine> expectedLines;

    /** ERP 业务金额输入。 */
    private List<CostBusinessAmountLine> businessAmountLines;

    /** 已由调用方取得的 WMS 事实；为空时由编排服务查询。 */
    private List<CostActualFact> actualFacts;

    /** 逆向事件可选的原结转定位信息。 */
    private List<CostOriginalSettlementReference> originalSettlementReferences;

    /** 币种。 */
    private String currency;

    /**
     * 成本事件所属租户，不能从当前登录用户推断。
     */
    private Long tenantId;

    /**
     * 成本事件所属组织，不能从当前登录用户推断。
     */
    private Long orgId;

    /**
     * 是否只允许公共库存事实；用于其他出库、盘亏等禁止消费专项库存的业务。
     */
    private Boolean publicOnly;

    /**
     * 业务来源单据类型，用于成本结转审计载荷。
     */
    private Integer businessSourceType;

    /**
     * 业务子类型，用于区分共用成本算法的具体业务场景。
     */
    private Integer businessSubType;

    /**
     * 业务行下允许的仓库、仓位和批次组合及数量；仅需限制实物来源时填写。
     */
    private Map<String, Map<String, BigDecimal>> expectedPhysicalQuantities;
}
