package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 修改管理员密码Vo对象
 *
 * @author kimi
 * @since 2023-03-29
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "SysAdminChangePwdVo", description = "修改管理员密码Vo对象")
public class SysAdminChangePwdVo {

    @NotNull(message = "{NotNull.SysAdminChangePwdVo.id}")
    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("新密码")
    @NotBlank(message = "{NotBlank.SysAdminChangePwdVo.newPassword}")
    private String newPassword;

    @ApiModelProperty("确认密码")
    @NotBlank(message = "{NotBlank.SysAdminChangePwdVo.confirmPassword}")
    private String confirmPassword;

}