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
@TableName("hr_employee_file_work_exp")
@ApiModel("员工档案-工作经历")
public class HrEmployeeFileWorkExp {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联基础信息表ID")
    private Long employeeId;

    @TableField("start_date")
    @ApiModelProperty("工作开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @TableField("end_date")
    @ApiModelProperty("工作结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @TableField("company_name")
    @ApiModelProperty("公司名称")
    private String companyName;

    @TableField("post_name")
    @ApiModelProperty("职位名称")
    private String postName;

    @TableField("leave_reason")
    @ApiModelProperty("离职原因，存储文本")
    private String leaveReason;

    @TableField("reason_detail")
    @ApiModelProperty("离职原因详情，存储文本")
    private String reasonDetail;

    @TableField("verifier")
    @ApiModelProperty("证明人")
    private String verifier;

    @TableField("verifier_phone")
    @ApiModelProperty("证明人联系方式")
    private String verifierPhone;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}