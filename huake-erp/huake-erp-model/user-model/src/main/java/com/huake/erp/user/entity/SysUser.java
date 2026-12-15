package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 用户信息
 *
 * @author xiaokang
 * @since 2022-12-05
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_user")
public class SysUser extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "user_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("用户ID")
    private Long userId;

    @TableField(value = "user_no")
    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("用户编号")
    private String userCode;

    @TableField(value = "real_name")
    @ApiModelProperty("用户昵称")
    private String realName;

    @TableField(value = "user_en_name")
    @ApiModelProperty("用户英文名")
    private String userEnName;

    @TableField(value = "user_email")
    @ApiModelProperty("工作邮箱")
    private String userEmail;

    @TableField(value = "phone_number")
    @ApiModelProperty("工作电话")
    private String phoneNumber;

    @TableField(value = "net_type")
    @ApiModelProperty("网络类型 0全部 1外网 2内网")
    private Integer netType;

    @TableField(value = "user_status")
    @ApiModelProperty("帐号状态0:正常，1：禁用")
    private Integer userStatus;

    @TableField(value = "remarks")
    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("在职状态")
    private Boolean jobStatus;

    @ApiModelProperty("离职（禁用）日期")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date dimissionDate;

    @ApiModelProperty("专用邮箱")
    private String specialEmail;

    @ApiModelProperty("贸易通账号")
    private String socialTrademanager;

    @ApiModelProperty("微信号")
    private String socialWechat;

    @ApiModelProperty("whatsapp账号")
    private String socialWhatsapp;

    @ApiModelProperty("入职时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date hireDate;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("是否默认组织")
    private Boolean isDefaultOrg;

    @ApiModelProperty("分管主管id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long branchLeader;

    @ApiModelProperty("直属主管id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long immediateLeader;

    @ApiModelProperty("账号ID")
    private Long accountId;

    @ApiModelProperty("租户名称")
    @TableField(exist = false)
    private String tenantName;

    @ApiModelProperty("是否绑定第三方登录（true-已绑定，false-未绑定）")
    @TableField(exist = false)
    private Boolean isThirdLoginBound;

    @ApiModelProperty("第三方登录类型（1-微信，2-QQ，3-钉钉等，取自sys_user_third_login的login_type）")
    @TableField(exist = false)
    private Integer thirdLoginType;

    @ApiModelProperty("第三方账号标识（如微信openid、钉钉unionid等，取自sys_user_third_login的identifier）")
    @TableField(exist = false)
    private String thirdLoginIdentifier;
}
