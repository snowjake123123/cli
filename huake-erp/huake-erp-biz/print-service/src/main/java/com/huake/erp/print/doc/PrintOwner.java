package com.huake.erp.print.doc;

import com.huake.erp.print.common.BankInfo;

/**
 * 单据上共用部分要用的信息：所属组织（公司、印章）、制单人、审批
 *
 * @param orgId      单据所属组织
 * @param preparedBy 制单人
 * @param approvalId 审批记录的单据 ID（一般就是单据 ID）
 * @param billStatus 单据状态（BizOrderStatusEnum 的值）；单据没有单据状态时为 null
 * @param flowState  审批状态（PcsFlowStateEnum 的值）；单据不走审批时为 null。给不给章见 {@link com.huake.erp.print.common.PrintSealPolicy}
 * @param bank       收款银行（单据财务信息里选的账户）；没有时为空
 * @param source     单据主表数据：补充字段（{@link com.huake.erp.print.schema.PrintFieldProfile}）从这里读；没有补充字段的单据为 null
 * @author kian
 * @since 2026-11-02
 */
public record PrintOwner(Long orgId, Long preparedBy, Long approvalId, Integer billStatus, Integer flowState, BankInfo bank, Object source) {
}
