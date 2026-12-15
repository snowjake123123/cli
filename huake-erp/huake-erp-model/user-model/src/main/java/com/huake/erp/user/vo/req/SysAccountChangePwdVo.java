package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 修改账号密码入参 VO
 *
 * @author xiaokang
 * @since 2022-12-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysAccountChangePwdVo", description = "修改账号密码Vo对象")
public class SysAccountChangePwdVo {

    @ApiModelProperty("老密码")
    @Size(message = "{Size.SysAccountChangePwdVo.oldPassword}", max = NumberConstants.TWENTY)
    private String oldPassword;

    @ApiModelProperty("新密码")
    @Size(message = "{Size.SysAccountChangePwdVo.newPassword}", max = NumberConstants.TWENTY)
    @NotBlank(message = "{NotBlank.SysAccountChangePwdVo.newPassword}")
    private String newPassword;

    @ApiModelProperty("确认密码")
    @Size(message = "{Size.SysAccountChangePwdVo.confirmPassword}", max = NumberConstants.TWENTY)
    @NotBlank(message = "{NotBlank.SysAccountChangePwdVo.confirmPassword}")
    private String confirmPassword;

}
