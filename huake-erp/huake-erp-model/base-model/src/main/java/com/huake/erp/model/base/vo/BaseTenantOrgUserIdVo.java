package com.huake.erp.model.base.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class BaseTenantOrgUserIdVo {

    private Long tenantId;
    private Long orgId;
    private Long userId;
}
