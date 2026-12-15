package com.huake.erp.wecom.dto;

import lombok.Data;

/**
 * 离职客户继承预检使用的ERP客户分管人分配项。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OwnerAssignment {

    /**
     * CUSTOMER档案ID。
     */
    private Long archiveId;

    /**
     * 接替人已手工匹配的ERP用户ID。
     */
    private Long sysUserId;
}
