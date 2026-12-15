package com.huake.erp.co.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 协同关联解除事件。
 *
 * @author Codex
 * @since 2026-07-23
 */
@Getter
@AllArgsConstructor
public class CoCollaborativeUnbindEvent {

    private final Long objectId;
    private final Integer objectType;
    private final Long relationId;
    private final Integer relationType;
    private final Long operatorId;
    private final String operatorName;
    private final Long tenantId;
    private final Long orgId;
}
