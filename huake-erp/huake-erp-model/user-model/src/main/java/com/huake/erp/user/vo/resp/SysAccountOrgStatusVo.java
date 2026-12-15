package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 账号在各组织的用户及启用状态（含已禁用的用户，不含已删除的用户、组织、租户）
 *
 * @author kian
 * @since 2026-10-26
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysAccountOrgStatusVo", description = "账号在各组织的用户及启用状态")
public class SysAccountOrgStatusVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("租户名称")
    private String tenantName;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("是否默认组织")
    private Boolean isDefaultOrg;

    @ApiModelProperty("用户状态 0启用 1禁用")
    private Integer userStatus;

    @ApiModelProperty("组织是否启用 0启用 1停用")
    private Integer orgEnabled;

    @ApiModelProperty("租户是否启用 0启用 1停用")
    private Integer tenantEnabled;
}
