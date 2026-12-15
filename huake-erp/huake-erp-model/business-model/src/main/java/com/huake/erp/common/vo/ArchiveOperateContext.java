package com.huake.erp.common.vo;

import com.huake.erp.model.base.constants.CommonConstants;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 档案异步事件操作上下文
 *
 * @author 杨海生
 * @since 2026-06-23
 */
@Getter
@Setter
public class ArchiveOperateContext implements Serializable {

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("操作人id")
    private Long operatorId;

    @ApiModelProperty("操作人名称")
    private String operatorName;

    public static ArchiveOperateContext of(Long tenantId, Long orgId, Long operatorId, String operatorName) {
        ArchiveOperateContext context = new ArchiveOperateContext();
        context.setTenantId(tenantId);
        context.setOrgId(orgId);
        context.setOperatorId(operatorId);
        context.setOperatorName(operatorName);
        return context;
    }

    public static ArchiveOperateContext system(Long tenantId, Long orgId) {
        ArchiveOperateContext context = new ArchiveOperateContext();
        context.setTenantId(tenantId);
        context.setOrgId(orgId);
        context.setOperatorId(CommonConstants.SYSTEM_BY);
        context.setOperatorName(CommonConstants.SYSTEM_NAME);
        return context;
    }
}
