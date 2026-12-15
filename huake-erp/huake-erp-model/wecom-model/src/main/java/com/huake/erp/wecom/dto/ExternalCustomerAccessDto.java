package com.huake.erp.wecom.dto;

import com.huake.erp.model.base.vo.PermissionParamVo;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 企微外部联系人资源权限查询参数。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ExternalCustomerAccessDto extends PermissionParamVo {

    /**
     * 是否允许访问尚未匹配 ERP 跟进人的外部联系人。
     */
    private Boolean includeUnmatched = false;
}
