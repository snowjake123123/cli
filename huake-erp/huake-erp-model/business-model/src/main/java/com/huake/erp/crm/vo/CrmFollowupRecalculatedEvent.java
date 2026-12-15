package com.huake.erp.crm.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.Set;

/**
 * 客户跟进处理完成后按需检查强开，并在事务提交后同步客户显示。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Getter
@AllArgsConstructor
public class CrmFollowupRecalculatedEvent {

    /**
     * 受影响客户。
     */
    private final List<Long> customerIds;

    /**
     * 受影响人员，空表示这些客户的全部当前人员。
     */
    private final List<Long> userIds;

    /**
     * 组织。
     */
    private final Long orgId;

    /**
     * 租户。
     */
    private final Long tenantId;

    /**
     * 客户与人员的精确组合；空表示按上述范围整体重算。
     */
    private final Set<String> ownerKeys;

    /**
     * 是否检查当前归属强开；仅刷新显示或原归属已换代时为 false。
     */
    private final boolean releaseRequired;

    /**
     * 即时强开检查的期限原因。仅刷新显示时为空。
     */
    private final Integer releaseReasonType;
}
