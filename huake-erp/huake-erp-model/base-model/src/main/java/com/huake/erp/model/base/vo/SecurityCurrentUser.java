package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 当前登录用户简要 信息
 *
 * @author xiaokang
 * @since 2025-08-19
 */
@Setter
@Getter
@ToString
public class SecurityCurrentUser implements Serializable {
    @Serial
    private static final long serialVersionUID = -8406304868815077832L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户名称")
    private String realName;

    @ApiModelProperty("原始用户id")
    private Long originalUserId;

    @ApiModelProperty("原始用户名称")
    private String originalRealName;

    private List<CurrUserRoleRespVo> roleList;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
