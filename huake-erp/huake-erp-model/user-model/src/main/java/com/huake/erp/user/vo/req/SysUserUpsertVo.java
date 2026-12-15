package com.huake.erp.user.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.google.common.collect.Lists;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-12-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysUserUpsertVo", description = "新增|编辑用户Vo对象")
public class SysUserUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6869199127752358732L;

    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysUserUpsertVo.userId}")
    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("员工编号")
    private String userCode;

    @ApiModelProperty("用户昵称")
    private String realName;

    @ApiModelProperty("用户英文名")
    private String userEnName;

    @ApiModelProperty("工作邮箱")
    @Size(message = "{Size.SysUserUpsertVo.userEmail}", max = NumberConstants.ONE_HUNDRED)
    @Email(message = "{Email.SysUserUpsertVo.userEmail}")
    private String userEmail;

    @ApiModelProperty("贸易通账号")
    private String socialTrademanager;

    @ApiModelProperty("微信号")
    private String socialWechat;

    @ApiModelProperty("whatsapp账号")
    private String socialWhatsapp;

    @ApiModelProperty("工作电话")
    @Size(message = "{Size.SysUserUpsertVo.phoneNumber}", max = NumberConstants.TWENTY)
    private String phoneNumber;

    @ApiModelProperty("网络类型 0全部 1外网 2内网")
    private Integer netType;

    @ApiModelProperty("专用邮箱")
    @Size(message = "{Size.SysUserUpsertVo.specialEmail}", max = NumberConstants.ONE_HUNDRED)
    private String specialEmail;


    @ApiModelProperty("入职时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date hireDate;

    @ApiModelProperty("在职状态")
    private Boolean jobStatus;


    @ApiModelProperty("组织ID")
    @NotNull(message = "{NotNull.SysUserUpsertVo.orgId}")
    private Long orgId;

    @ApiModelProperty("分管主管id 同一个组织下 分管主管只有一个")
    private Long branchLeader;

    @ApiModelProperty("直属主管id 同一个组织下 直属主管只有一个")
    private Long immediateLeader;

    @NotEmpty(message = "{NotEmpty.SysUserUpsertVo.roleIds}")
    @ApiModelProperty("角色ids")
    private List<Long> roleIds = Lists.newArrayList();

    @ApiModelProperty("部门ids")
    @NotEmpty(message = "{NotEmpty.SysUserUpsertVo.deptIds}")
    private List<Long> deptIds = Lists.newArrayList();

    @ApiModelProperty("岗位id")
    @NotEmpty(message = "{NotEmpty.SysUserUpsertVo.postIds}")
    private List<Long> postIds = Lists.newArrayList();
}
