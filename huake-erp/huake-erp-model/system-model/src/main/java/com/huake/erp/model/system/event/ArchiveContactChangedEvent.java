package com.huake.erp.model.system.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

/**
 * ERP档案联系人新增、联系方式变化或联系人删除事件。
 *
 * <p>事件仅携带定位关系所需的主键和边界字段，不携带手机号、邮箱等敏感信息。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@AllArgsConstructor
public class ArchiveContactChangedEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * ERP档案联系人ID。
     */
    private final Long archiveContactId;
    /**
     * 所属档案ID。
     */
    private final Long moduleId;
    /**
     * 租户ID。
     */
    private final Long tenantId;
    /**
     * ERP组织ID。
     */
    private final Long orgId;
    /**
     * sys_contact.module_name。
     */
    private final String moduleName;
    /**
     * 变化类型：CREATED、UPDATED或DELETED。
     */
    private final String changeType;
}
