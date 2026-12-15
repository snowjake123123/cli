package com.huake.erp.wecom.dto;

import lombok.Data;

/**
 * 企微离职交接的ERP分管人替换项。
 *
 * @author sunxk
 * @since 2026-08-18
 */
@Data
public class OwnerReplacementAssignment {
    private Long archiveId;
    private Long sourceSysUserId;
    private Long takeoverSysUserId;
}
