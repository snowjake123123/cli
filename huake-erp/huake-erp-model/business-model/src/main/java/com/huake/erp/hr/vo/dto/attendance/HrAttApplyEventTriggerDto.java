package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

/**
 * 考勤申请可靠事件实时触发消息体。
 *
 * <p>消息只携带事件定位信息，业务状态以 hr_att_apply_event 表为准；
 * 消费端按事件 ID 领取租约后执行，消息重复或丢失均不影响最终一致性。</p>
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Getter
@Setter
public class HrAttApplyEventTriggerDto {

    /**
     * 租户ID
     */
    private Long tenantId;

    /**
     * 组织ID
     */
    private Long orgId;

    /**
     * 事件ID
     */
    private Long eventId;

    /**
     * 事件幂等键，仅用于日志排查
     */
    private String eventKey;
}
