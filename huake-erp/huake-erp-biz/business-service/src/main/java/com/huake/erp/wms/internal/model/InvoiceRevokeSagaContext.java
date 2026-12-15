package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 普通销售出运计划撤回 Saga 的冻结业务上下文。
 *
 * <p>只保存成本逆向和最终撤回需要的稳定身份、旧状态及成本预期行，恢复时不重新读取
 * 前端报文，也不重新生成 WMS 操作号。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class InvoiceRevokeSagaContext {

    /** 根出运计划单 ID。 */
    private Long rootInvoiceId;

    /** 根出运计划单编号快照。 */
    private String rootInvoiceCode;

    /** 最终状态必须同步推进的根单和子单 ID。 */
    private List<Long> invoiceIds;

    /** 根单和子单在登记撤回时的业务状态快照。 */
    private List<InvoiceRevokeStateSnapshot> stateSnapshots;

    /** 成本结转币种。 */
    private String currency;

    /** 租户 ID，用于恢复任务下重新获取来源锁。 */
    private Long tenantId;

    /** 组织 ID。 */
    private Long orgId;

    /** 动作 40 出库冲销对应的成本预期行。 */
    private List<CostExpectedLine> reverseCostExpectedLines;

    /** 出库冲销成本业务金额行，撤回场景固定为零。 */
    private List<CostBusinessAmountLine> reverseCostBusinessAmountLines;

    /**
     * 发起撤回的操作人快照，恢复任务发送下游撤回消息时使用。
     */
    private SimpleUserInfo operator;
}
