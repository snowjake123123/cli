package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 电商出库 Saga 的不可变业务上下文。
 *
 * <p>只保存成本结转与最终状态回写需要的业务快照，不包含 Saga 租约、重试等技术状态。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@Setter
public class EcommerceOutboundSagaContext {

    /** 电商出库单 ID。 */
    private Long outboundBillId;

    /** 登记时出库状态，最终回写时作为 CAS 期望值。 */
    private Integer billStatus;

    /** 登记时审批状态，最终回写时作为 CAS 期望值。 */
    private Integer flowStatus;

    /** 全部步骤完成后的目标审批状态。 */
    private Integer targetFlowStatus;

    /** 成本结转币种快照。 */
    private String currency;

    /** 成本事件所属租户 ID。 */
    private Long tenantId;

    /** 成本事件所属组织 ID。 */
    private Long orgId;

    /** 按出库 SKU 固化的成本预期行。 */
    private List<CostExpectedLine> expectedLines;

    /** 按出库 SKU 固化的业务金额行。 */
    private List<CostBusinessAmountLine> businessAmountLines;

    /** 成本同步使用的执行出库单快照。 */
    private ExecutionBillInfoDto executionBill;
}
