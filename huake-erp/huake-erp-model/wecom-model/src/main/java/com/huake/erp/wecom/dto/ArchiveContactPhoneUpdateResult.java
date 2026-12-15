package com.huake.erp.wecom.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * ERP档案联系人电话更新结果。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@AllArgsConstructor
public class ArchiveContactPhoneUpdateResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private ArchiveContactSnapshot contact;
    private String previousPhone;
    private boolean changed;
}
