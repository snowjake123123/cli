package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 用户邀请绑定参数
 *
 * @author lwk
 * @since 2025-08-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SysRegisterBindVo", description = "SysRegisterBindVo对象")
public class SysRegisterBindVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -520787375122143514L;

    @ApiModelProperty("账号")
    @NotBlank(message = "{NotBlank.SysRegisterBindVo.username}")
    private String username;

    @ApiModelProperty("密码")
    @NotBlank(message = "{NotBlank.SysRegisterBindVo.password}")
    @Size(message = "{Size.SysRegisterBindVo.password}", max = NumberConstants.TWENTY)
    private String password;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("直属主管id集合")
    private Long immediateLeader;

    @ApiModelProperty("邀请id")
    private Long inviteId;

}
