package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 确认通知事务提交后的异步唤醒信号，任务表负责持久化兜底。
 *
 * @author sunxk
 * @since 2026-11-26
 */
@Getter
@AllArgsConstructor
public class HrAttConfirmMessageEvent {
    @ApiModelProperty("通知批次ID")
    private final Long batchId;
    @ApiModelProperty("组织ID")
    private final Long orgId;
    @ApiModelProperty("租户ID")
    private final Long tenantId;
}
