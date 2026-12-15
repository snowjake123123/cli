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
 * @since 2026-04-01
 */
@Data
@TableName("hr_employee_file_contract")
@ApiModel("员工档案-合同信息")
public class HrEmployeeFileContract {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联基础信息表ID")
    private Long employeeId;

    @TableField("sign_company")
    @ApiModelProperty("合同签署公司")
    private String signCompany;

    @TableField("contract_type")
    @ApiModelProperty("合同类型:数据来源辅助资料")
    private Long contractType;

    @TableField("start_date")
    @ApiModelProperty("合同开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @TableField("end_date")
    @ApiModelProperty("合同结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @TableField("contract_term")
    @ApiModelProperty("合同期限描述")
    private String contractTerm;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}