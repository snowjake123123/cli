package com.huake.erp.model.base.model;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 租户信息表(SysTenant)实体类
 *
 * @author sunxk
 * @since 2023-01-04
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_tenant")
@ApiModel(value = "SysTenant", description = "租户信息表")
public class SysTenant extends BaseModel {

    @Serial
    private static final long serialVersionUID = -45810409186823487L;

    @TableId
    private Long tenantId;
    private String tenantName;
    private String tenantCode;
    private String tenantMail;
    private String phone;
    private Integer createSource;
    private String remarks;
    private Integer isEnabled;
    private Long createBy;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
    private Long updateBy;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
    private Integer deleteFlag;
    private String tenantAccount;
    private String orgNameDefault;
    private String adminName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date firstSignatureDate;
    private Long salesCompany;
    private Integer principalType;
    private Integer coopStatus;
    private Long serviceBureau;
    private Integer payType;
    private String businessLicense;
    private String powerOfAttorney;
    private String authorizationCode;
    @JsonFormat(pattern = "yyyy-MM-dd hh:mm:ss", timezone = "GMT+8")
    private Date authorizationCodeFailureTime;

    @TableField(value = "is_default_pwd")
    @ApiModelProperty("是否默认密码")
    private Boolean isDefaultPwd = true;

    @TableField(value = "password")
    @ApiModelProperty("密码")
    private String password;
}

