package com.huake.erp.wecom.dto;

import lombok.Data;

/**
 * 企微组织绑定概览统计内部传输对象。
 *
 * @author sunxk
 * @since 2026-08-05
 */
@Data
public class WecomOrgBindOverviewCountDto {

    /**
     * 当前在职企微内部员工总数。
     */
    private Long internalUserTotal;

    /**
     * 已建立有效ERP用户匹配关系的内部员工数量。
     */
    private Long internalUserMatched;

    /**
     * 当前有效企微外部联系人总数。
     */
    private Long externalCustomerTotal;

    /**
     * 已建立至少一条有效ERP档案关系的外部联系人数量。
     */
    private Long externalCustomerMatched;
}
