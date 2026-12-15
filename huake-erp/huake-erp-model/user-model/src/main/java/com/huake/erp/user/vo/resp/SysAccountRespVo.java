package com.huake.erp.user.vo.resp;


import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 账号内容响应
 *
 * @author kimi
 * @since 2024-08-22
 **/
@Setter
@Getter
@ApiModel(value = "SysAccountRespVo", description = "用户账号表-实体类")
public class SysAccountRespVo implements Serializable {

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
     * 帐号状态0:正常 1:禁用
     */
    @ApiModelProperty("帐号状态0:正常 1:禁用")
    private Integer accountStatus;
    /**
     * 账号来源0:录入 1:注册
     */
    @ApiModelProperty("账号来源0:录入 1:注册")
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
    private String accountAvatarPath;

    @ApiModelProperty("电子签章id")
    private Long electronicSignature;

    @ApiModelProperty("电子签章path")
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
     * 性别0:男，1:女
     */
    @ApiModelProperty("性别0:男，1:女")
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
    @ApiModelProperty("Linkedin账号")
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
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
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
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}


