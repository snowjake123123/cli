package com.huake.erp.user.vo.resp;


import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Setter
@Getter
@ApiModel(value = "SysAccountUserRespVo")
public class SysAccountUserRespVo implements Serializable {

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
    private Boolean hasOrgUser;
    private Integer userDisabled;

}


