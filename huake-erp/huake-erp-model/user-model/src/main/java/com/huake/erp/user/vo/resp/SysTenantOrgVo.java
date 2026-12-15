package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 租户组织vo
 *
 * @author xiaokang
 * @since 2024-08-20
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "SysTenantOrgVo", description = "SysTenantOrgVo 对象")
public class SysTenantOrgVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6817831696345483821L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("登录手机号")
    private String accountPhone;

    @ApiModelProperty("登录邮箱")
    private String accountEmail;

    @ApiModelProperty("账号密码")
    private String accountPassword;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("租户名")
    private String tenantName;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("推送消息的语言版本")
    private String lang;

    @ApiModelProperty("公司logo")
    private String orgLogoPath;

    @ApiModelProperty("是否默认组织")
    private Boolean isDefaultOrg;

    @ApiModelProperty("租户版本ID")
    private Long pvId;

    @ApiModelProperty("租户版本名称")
    private String pvName;

}
