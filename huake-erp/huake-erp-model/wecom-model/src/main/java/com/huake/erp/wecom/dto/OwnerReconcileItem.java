package com.huake.erp.wecom.dto;

import lombok.Data;

/**
 * 企微客户跟进人追加为ERP客户分管人的对账项。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OwnerReconcileItem {

    /**
     * 外部联系人镜像ID。
     */
    private Long externalCustomerId;

    /**
     * CUSTOMER类型主关联对应的ERP客户ID。
     */
    private Long archiveId;

    /**
     * 企微跟进人内部员工ID。
     */
    private Long internalUserId;

    /**
     * 跟进人手工匹配的ERP用户ID。
     */
    private Long sysUserId;
}
