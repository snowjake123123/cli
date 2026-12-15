package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-04-02
 */

@Data
@TableName("hr_employee_file_credential")
@ApiModel("员工档案-证件信息")
public class HrEmployeeFileCredential {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联员工基础信息ID")
    private Long employeeId;

    @TableField("id_type")
    @ApiModelProperty("证件类型：1-居民身份证、2-港澳台通行证、3-外国人永久居留证、4-军官证/士兵证、5-驾驶证、6-其他")
    private Integer idType;

    @TableField("id_no")
    @ApiModelProperty("证件号码")
    private String idNo;

    @TableField("id_start_date")
    @ApiModelProperty("证件有效期开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date idStartDate;

    @TableField("id_end_date")
    @ApiModelProperty("证件有效期结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date idEndDate;

    @TableField("passport_no")
    @ApiModelProperty("护照号码")
    private String passportNo;

    @TableField("passport_start_date")
    @ApiModelProperty("护照有效期开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date passportStartDate;

    @TableField("passport_end_date")
    @ApiModelProperty("护照有效期结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date passportEndDate;

    @TableField("fund_account")
    @ApiModelProperty("个人公积金账号")
    private String fundAccount;

    @TableField("social_security_account")
    @ApiModelProperty("个人社保账号")
    private String socialSecurityAccount;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

}
