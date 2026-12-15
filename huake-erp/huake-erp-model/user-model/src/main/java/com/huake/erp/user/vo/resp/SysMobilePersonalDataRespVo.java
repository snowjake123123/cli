package com.huake.erp.user.vo.resp;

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
 * app登录获取用户信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-17
 */
@Getter
@Setter
@ToString
@ApiModel("app登录获取用户信息响应实体类")
public class SysMobilePersonalDataRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6221310315707026212L;

    @ApiModelProperty("账号ID")
    private Long accountId;

    @ApiModelProperty("登录手机号")
    private String accountPhone;

    @ApiModelProperty("登录邮箱")
    private String accountEmail;

    @ApiModelProperty("性别0:男，1:女")
    private Integer idCardSex;

    @ApiModelProperty("身份证号")
    private String idCardNumber;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户编号")
    private String userCode;

    @ApiModelProperty("工号")
    private String userNo;

    @ApiModelProperty("用户姓名")
    private String realName;

    @ApiModelProperty("英文名")
    private String userEnName;

    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthdayDate;

    @ApiModelProperty("日历类型，1：阳历，2：阴历")
    private Integer calendarType;

    @ApiModelProperty("工作电话")
    private String phoneNumber;

    @ApiModelProperty("工作邮箱")
    private String userEmail;

    @ApiModelProperty("软件版本")
    private String pvName;

    @ApiModelProperty("版本号")
    private String softwareVersion;

}
