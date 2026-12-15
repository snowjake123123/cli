package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @author jiangzc
 * @since 2026-04-01
 */
@Data
@TableName("hr_employee_file_bank")
@ApiModel("员工档案-银行账户信息")
public class HrEmployeeFileBank {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联基础信息表ID")
    private Long employeeId;

    @TableField("account_name")
    @ApiModelProperty("开户名")
    private String accountName;

    @TableField("bank_card_no")
    @ApiModelProperty("银行卡号")
    private String bankCardNo;

    @TableField("bank_id")
    @ApiModelProperty("开户银行ID，关联基础数据银行表")
    private Long bankId;

    @TableField("bank_name")
    @ApiModelProperty("开户银行名称")
    private String bankName;

    @TableField("bank_branch")
    @ApiModelProperty("开户支行")
    private String bankBranch;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
