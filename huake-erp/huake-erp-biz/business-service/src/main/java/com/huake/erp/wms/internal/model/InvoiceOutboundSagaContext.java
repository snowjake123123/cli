package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 普通销售出库 Saga 固化上下文。
 *
 * <p>普通仓与工厂直发共用本上下文。重试只使用登记时固化的成本和状态快照，
 * 不重新读取前端提交报文或生成新的操作号。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class InvoiceOutboundSagaContext {

    /**
     * 原始出运计划单ID，用于检查同一出运计划是否仍有未结束的库存处理任务。
     */
    private Long rootInvoiceId;

    /**
     * 普通销售出库单 ID。
     */
    private Long outboundBillId;

    /**
     * 是否按每张出库单分别累计数量；旧任务此值为空时，继续按原整张出运计划单的规则处理。
     */
    private Boolean perOutboundQuantity;

    /**
     * 登记时出库单状态。
     */
    private Integer expectedBillStatus;

    /**
     * 流程稳定后的审批状态。
     *
     * <p>启用审批时为已同意，未启用审批和自动直发时为无审批。该状态仅作为最终
     * 完成步骤 CAS 的目标值；旧值取执行时锁内重读的行值审批状态。</p>
     */
    private Integer stableApprovalStatus;

    /**
     * 成本结转币种。
     */
    private String currency;

    /**
     * 成本事件租户。
     */
    private Long tenantId;

    /**
     * 成本事件组织。
     */
    private Long orgId;

    /**
     * 成本结转预期行快照。
     */
    private List<CostExpectedLine> expectedLines;

    /**
     * 成本结转业务金额快照。
     */
    private List<CostBusinessAmountLine> businessAmountLines;

    /**
     * 成本同步使用的执行单快照。
     */
    private ExecutionBillInfoDto executionBill;
}
