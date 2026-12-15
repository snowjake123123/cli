package com.huake.erp.hr.event;

/**
 * 员工申请达到面谈业务触发时点的事件，用于即时生成当天面谈任务。
 *
 * <p>沿用原提交事件类型：入职在本次审批完成档案处理后发布，其余申请在提交成功后发布。
 *
 * @param triggerApply 面谈规则触发申请类型
 * @param applyId 申请单 ID
 * @param tenantId 租户 ID
 * @author 杨海生
 * @since 2026-10-27
 */
public record HrTalkApplySubmittedEvent(Integer triggerApply, Long applyId, Long tenantId) {
}
