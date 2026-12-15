package com.huake.erp.user.vo.resp.app;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * APP端切换账号-可切换用户列表VO
 * <p>
 * 对齐PC端 SysUserVo 全部字段，额外增加头像路径
 * </p>
 *
 * @author codebuddy
 * @since 2026-05-15
 */
@Getter
@Setter
@ApiModel("APP端切换账号-可切换用户列表VO")
public class SwitchAccountUserVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("用户编号")
    private String userCode;

    @ApiModelProperty("姓名")
    private String realName;

    @ApiModelProperty("英文名")
    private String userEnName;

    @ApiModelProperty("工作电话")
    private String phoneNumber;

    @ApiModelProperty("工作邮箱")
    private String userEmail;

    @ApiModelProperty("贸易通账号")
    private String socialTrademanager;

    @ApiModelProperty("微信号")
    private String socialWechat;

    @ApiModelProperty("whatsapp账号")
    private String socialWhatsapp;

    @ApiModelProperty("登录手机号")
    private String accountPhone;

    @ApiModelProperty("登录邮箱")
    private String accountEmail;

    @ApiModelProperty("网络类型 0全部 1外网 2内网")
    private Integer netType;

    @ApiModelProperty("帐号状态 0启用1禁用")
    private Integer userStatus;

    @ApiModelProperty("删除标志0未删除1已删除")
    private Integer deleteFlag;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("在职状态")
    private Boolean jobStatus;

    @ApiModelProperty("专用邮箱")
    private String specialEmail;

    @ApiModelProperty("贸易通账号")
    private String trademanager;

    @ApiModelProperty("入职时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date hireDate;

    @ApiModelProperty("角色数量")
    private Integer roleCount;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("分管主管id")
    private Long branchLeader;

    @ApiModelProperty("分管主管名称")
    private String branchLeaderName;

    @ApiModelProperty("直属主管id")
    private Long immediateLeader;

    @ApiModelProperty("直属主管名称")
    private String immediateLeaderName;

    @ApiModelProperty("部门信息")
    private String deptName;

    @ApiModelProperty("角色信息")
    private String roleName;

    @ApiModelProperty("岗位信息")
    private String postName;

    @ApiModelProperty("角色信息ID")
    private String roleId;

    @ApiModelProperty("岗位信息ID")
    private String postId;

    @ApiModelProperty("头像路径")
    private String avatarPath;
}
