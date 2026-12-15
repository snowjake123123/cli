package com.huake.erp.model.system.vo;

import com.huake.erp.model.base.constants.CommonConstants;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 邮件营销点数操作人上下文
 *
 * @author 杨海生
 * @since 2026-04-07
 */
@Getter
@Setter
@ToString
public class TenantEmailMarketingQuotaOperateContext {

    /**
     * 租户ID
     */
    private Long tenantId;

    /**
     * 机构ID
     */
    private Long orgId;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 操作人名称
     */
    private String operatorName;

    private String name;

    /**
     * 异步/定时场景统一视为系统操作
     */
    public static TenantEmailMarketingQuotaOperateContext system(Long tenantId, Long orgId, String name) {
        TenantEmailMarketingQuotaOperateContext context = new TenantEmailMarketingQuotaOperateContext();
        context.setTenantId(tenantId);
        context.setOrgId(orgId);
        context.setOperatorName("系统");
        context.setOperatorId(CommonConstants.SYSTEM_BY);
        context.setName(name);
        return context;
    }
}
