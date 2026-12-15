package com.huake.erp.user.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 用户签名内容DTO
 *
 * @author 杨海生
 * @since 2025-7-25
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "UserSignContentDto", description = "用户签名内容DTO")
public class UserSignContentDto implements Serializable {

    @ApiModelProperty("中文姓名")
    private String userNameCn;

    @ApiModelProperty("英文姓名")
    private String userNameEn;

    @ApiModelProperty("岗位中文名称")
    private String userPostCn;

    @ApiModelProperty("岗位英文名称")
    private String userPostEn;

    @ApiModelProperty("工作电话")
    private String phoneNumber;

    @ApiModelProperty("联系电话")
    private String contactNumber;

    @ApiModelProperty("whatsapp")
    private String whatsapp;

    @ApiModelProperty("wechat")
    private String wechat;

    @ApiModelProperty("skype")
    private String skype;

    @ApiModelProperty("qq")
    private String qq;

    @ApiModelProperty("facebook")
    private String facebook;

    @ApiModelProperty("linkedin")
    private String linkedin;

    @ApiModelProperty("twitter")
    private String twitter;

    @ApiModelProperty("公司名称")
    private String orgName;

    @ApiModelProperty("公司英文名称")
    private String orgNameEn;

    @ApiModelProperty("公司网址")
    private String website;

    @ApiModelProperty("公司中文地址")
    private String addressCn;

    @ApiModelProperty("公司英文地址")
    private String addressEn;

    @ApiModelProperty("公司邮箱编码")
    private String postCode;
}