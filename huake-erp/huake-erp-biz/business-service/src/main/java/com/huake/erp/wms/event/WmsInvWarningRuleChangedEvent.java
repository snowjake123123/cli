package com.huake.erp.wms.event;

import lombok.Getter;

/**
 * 库存预警规则变更事件。
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Getter
public class WmsInvWarningRuleChangedEvent {

    private final Long ruleId;
    private final Long orgId;
    private final boolean deleted;

    public WmsInvWarningRuleChangedEvent(Long ruleId, Long orgId, boolean deleted) {
        this.ruleId = ruleId;
        this.orgId = orgId;
        this.deleted = deleted;
    }
}
