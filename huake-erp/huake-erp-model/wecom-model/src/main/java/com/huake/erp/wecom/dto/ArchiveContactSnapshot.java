package com.huake.erp.wecom.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * ERP档案联系人实时快照。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ArchiveContactSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String archiveType;
    private Long archiveId;
    private String archiveCode;
    private String archiveName;
    private Long archiveContactId;
    private String archiveContactName;
    private String phone;
}
