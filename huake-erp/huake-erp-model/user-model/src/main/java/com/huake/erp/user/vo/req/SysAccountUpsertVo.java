package com.huake.erp.user.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 新增|编辑用户 账号Vo对象
 *
 * @author xiaokang
 * @since 2024-08-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysAccountUpsertVo", description = "新增|编辑用户 账号Vo对象")
public class SysAccountUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6869199127752358732L;
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.SysAccountUpsertVo.accountId}")
    private Long accountId;

    /**
     * 登录账号-11位数字手机号（全系统唯一）
     */
    @ApiModelProperty("登录账号-11位数字手机号（全系统唯一）")
    @NotBlank(message = "{NotBlank.SysAccountUpsertVo.accountPhone}")
    private String accountPhone;
    /**
     * 登录账号-邮箱（全系统唯一）
     */
    @ApiModelProperty("登录账号-邮箱（全系统唯一）")
    @Email(message = "{Email.SysAccountUpsertVo.accountEmail}")
    @NotBlank(message = "{NotBlank.SysAccountUpsertVo.accountEmail}")
    private String accountEmail;
    /**
     * 登录账号-用户名（全系统唯一）
     */
    @ApiModelProperty("登录账号-用户名（全系统唯一）")
    private String accountName;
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
     * twitter账号
     */
    @ApiModelProperty("twitter账号")
    private String socialTwitter;
    /**
     * 钉钉
     */
    @ApiModelProperty(value = "钉钉")
    private String socialDingTalk;

    @ApiModelProperty("附件信息")
    private List<BizFileReqVo> fileReq;

    @ApiModelProperty(value = "是否默认组织", hidden = true)
    private Boolean isDefaultOrg = false;

}
