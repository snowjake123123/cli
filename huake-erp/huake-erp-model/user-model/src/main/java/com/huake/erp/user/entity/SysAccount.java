package com.huake.erp.user.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 用户账号表(SysAccount)实体类
 *
 * @author xiaokang
 * @since 2024-08-19 11:15:43
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_account")
@ApiModel(value = "SysAccount", description = "用户账号表-实体类")
public class SysAccount implements Serializable {

    @Serial
    private static final long serialVersionUID = 819845978587226395L;
    /**
     * 账号ID
     */
    @ApiModelProperty("账号ID")
    @TableId
    private Long accountId;
    /**
     * 登录账号-11位数字手机号（全系统唯一）
     */
    @ApiModelProperty("登录账号-11位数字手机号（全系统唯一）")
    private String accountPhone;
    /**
     * 登录账号-邮箱（全系统唯一）
     */
    @ApiModelProperty("登录账号-邮箱（全系统唯一）")
    private String accountEmail;
    /**
     * 登录账号-用户名（全系统唯一）
     */
    @ApiModelProperty("登录账号-用户名（全系统唯一）")
    private String accountName;
    /**
     * 账号密码
     */
    @ApiModelProperty("账号密码")
    private String accountPassword;

    /**
     * 试用账号明文密码
     */
    @ApiModelProperty("试用账号明文密码")
    private String password;

    /**
     * 是否默认密码
     */
    @ApiModelProperty("是否默认密码")
    private Boolean isDefaultPwd = true;
    /**
     * 帐号状态0:正常 1:禁用
     */
    @ApiModelProperty("帐号状态0:正常 1:禁用")
    private Integer accountStatus;
    /**
     * 账号来源0:注册 1:试用
     */
    @ApiModelProperty("账号来源0:注册 1:试用")
    private Integer accountSource;
    /**
     * 头像id
     */
    @ApiModelProperty("头像id")
    private Long accountAvatarId;
    /**
     * 头像url
     */
    @ApiModelProperty("头像url")
    @TableField(exist = false)
    private String accountAvatarPath;

    @ApiModelProperty("电子签章id")
    private Long electronicSignature;

    @ApiModelProperty("电子签章path")
    @TableField(exist = false)
    private String electronicSignaturePath;
    /**
     * 身份证号
     */
    @ApiModelProperty("身份证号")
    private String idCardNumber;
    /**
     * 身份证真实姓名
     */
    @ApiModelProperty("身份证真实姓名")
    private String idCardName;
    /**
     * 性别0:男，1:女，2未知
     */
    @ApiModelProperty("性别0:男，1:女，2未知")
    private Integer idCardSex;
    /**
     * 英文名（昵称）
     */
    @ApiModelProperty("英文名（昵称）")
    private String nickName;
    /**
     * 出生日期
     */
    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthdayDate;

    /**
     * 日历类型
     */
    @ApiModelProperty("日历类型，1：阳历，2：阴历")
    private Integer calendarType;
    /**
     * 微信号
     */
    @ApiModelProperty("微信号")
    private String socialWechat;
    /**
     * whatsapp账号
     */
    @ApiModelProperty("whatsapp账号")
    private String socialWhatsapp;
    /**
     * QQ号
     */
    @ApiModelProperty("QQ号")
    private String socialQq;
    /**
     * facebook账号
     */
    @ApiModelProperty("facebook账号")
    private String socialFacebook;
    /**
     * linkedin账号
     */
    @ApiModelProperty("linkedin账号")
    private String socialLinkedin;
    /**
     * teitter账号
     */
    @ApiModelProperty("twitter账号")
    private String socialTwitter;
    /**
     * 钉钉
     */
    @ApiModelProperty(value = "钉钉")
    private String socialDingTalk;
    /**
     * 删除标志0：正常，1：删除
     */
    @ApiModelProperty("删除标志0：正常，1：删除")
    private Integer deleteFlag;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("推送消息的语言版本")
    private String lang;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Date createTime;
    /**
     * 更新人
     */
    @ApiModelProperty("更新人")
    private Long updateBy;
    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    private Date updateTime;
    /**
     * 最后登录租户
     */
    @ApiModelProperty("最后登录租户")
    private Long lastTenantId;
}