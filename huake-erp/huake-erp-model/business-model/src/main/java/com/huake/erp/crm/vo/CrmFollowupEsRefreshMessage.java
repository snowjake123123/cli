package com.huake.erp.crm.vo;

import java.util.List;

/**
 * 按组织和客户定位本次需要重新读取的跟进索引事实。
 *
 * @param tenantId 租户 ID
 * @param orgId 组织 ID
 * @param customerIds 待同步的客户 ID
 * @param refreshCustomerDocument 是否同时同步客户状态、公海信息和分管关系，旧消息缺省为 false
 * @author 杨海生
 * @since 2026-11-25
 */
public record CrmFollowupEsRefreshMessage(Long tenantId, Long orgId, List<Long> customerIds,
                                           boolean refreshCustomerDocument) {

    /**
     * 兼容原有调用，仅刷新待跟进索引事实。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerIds 待同步的客户 ID
     */
    public CrmFollowupEsRefreshMessage(Long tenantId, Long orgId, List<Long> customerIds) {
        this(tenantId, orgId, customerIds, false);
    }
}
