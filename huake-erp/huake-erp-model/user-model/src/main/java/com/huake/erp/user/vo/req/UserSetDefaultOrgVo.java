package com.huake.erp.user.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 设为默认组织
 *
 * @author xiaokang
 * @since 2024-08-27
 */
@Getter
@Setter
@ToString
@ApiModel(value = "UserSetDefaultOrgVo", description = "设为默认组织VO对象")
public class UserSetDefaultOrgVo {

    @NotEmpty(message = "{NotEmpty.UserSetDefaultOrgVo.userIds}")
    @ApiModelProperty("用户")
    private List<Long> userIds;

    @NotNull(message = "{NotNull.UserSetDefaultOrgVo.orgId}")
    @ApiModelProperty("组织ID")
    private Long orgId;

}
