package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 用户邀请注册请求参数
 *
 * @author lwk
 * @since 2025-08-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SysRegisterVo", description = "SysRegisterVo对象")
public class SysRegisterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7658628883629600422L;

    @ApiModelProperty(value = "是否需要同步下发人事模块 (内部系统互调时设为 false，防止死循环)", hidden = true)
    private Boolean needSync = true;


    @ApiModelProperty("手机号")
    @NotBlank(message = "{NotBlank.SysRegisterVo.phone}")
    @Size(message = "{Size.SysRegisterVo.phone}", max = 11)
    private String phone;

    @ApiModelProperty("邮箱")
    @Email(message = "{Email.SysRegisterVo.email}")
    @NotBlank(message = "{NotBlank.SysRegisterVo.email}")
    private String email;

    @ApiModelProperty("姓名")
    @Size(message = "{Size.SysRegisterVo.name}", max = 64)
    @NotBlank(message = "{NotBlank.SysRegisterVo.name}")
    private String name;

    @ApiModelProperty("性别0:男，1:女，2未知")
    @NotNull(message = "{NotNull.SysRegisterVo.sex}")
    private Integer sex;

    @ApiModelProperty("身份证")
    private String idCardNumber;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("英文名")
    private String userEnName;

    @ApiModelProperty("入职时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date hireDate;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("直属主管id集合")
    private Long immediateLeader;

    @ApiModelProperty("邀请id")
    @NotNull(message = "{NotNull.SysRegisterVo.inviteId}")
    private Long inviteId;

}
