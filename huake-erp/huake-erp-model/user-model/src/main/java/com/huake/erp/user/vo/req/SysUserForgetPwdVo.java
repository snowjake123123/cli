package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Getter
@Setter
@ToString
@ApiModel("忘记密码参数实体类")
public class SysUserForgetPwdVo {

    @NotNull(message = "{NotNull.SysUserForgetPwdVo.userName}")
    @ApiModelProperty("用户登录名")
    private String userName;

    @NotNull(message = "{NotNull.SysUserForgetPwdVo.verificationCode}")
    @ApiModelProperty("验证码")
    private String verificationCode;

    @ApiModelProperty("验证码接收方式：0手机号1邮箱")
    private Integer codeType;

    @ApiModelProperty("新密码")
    @NotBlank(message = "{NotBlank.SysUserForgetPwdVo.newPassword}")
    @Size(message = "{Size.SysUserForgetPwdVo.newPassword}", max = NumberConstants.TWENTY)
    private String newPassword;

    @ApiModelProperty("确认密码")
    @NotBlank(message = "{NotBlank.SysUserForgetPwdVo.confirmPassword}")
    @Size(message = "{Size.SysUserForgetPwdVo.confirmPassword}", max = NumberConstants.TWENTY)
    private String confirmPassword;

}
