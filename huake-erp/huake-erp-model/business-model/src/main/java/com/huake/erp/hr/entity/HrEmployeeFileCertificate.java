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
@TableName("hr_employee_file_certificate")
@ApiModel("员工档案-资格证书")
public class HrEmployeeFileCertificate {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联基础信息表ID")
    private Long employeeId;

    @TableField("cert_name")
    @ApiModelProperty("证书名称")
    private String certName;

    @TableField("issue_date")
    @ApiModelProperty("发证日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date issueDate;

    @TableField("valid_end_date")
    @ApiModelProperty("有效期至")
    private Date validEndDate;

    @TableField("cert_no")
    @ApiModelProperty("证书编号")
    private String certNo;

    @TableField("issue_org")
    @ApiModelProperty("发证机构")
    private String issueOrg;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
