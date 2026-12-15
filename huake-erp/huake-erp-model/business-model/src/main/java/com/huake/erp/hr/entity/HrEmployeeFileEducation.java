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
@TableName("hr_employee_file_education")
@ApiModel("员工档案-教育背景")
public class HrEmployeeFileEducation {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("employee_id")
    @ApiModelProperty("关联基础信息表ID")
    private Long employeeId;

    @TableField("start_date")
    @ApiModelProperty("就读开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @TableField("end_date")
    @ApiModelProperty("就读结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @TableField("school_name")
    @ApiModelProperty("学校名称")
    private String schoolName;

    @TableField("major")
    @ApiModelProperty("专业")
    private String major;

    @TableField("education_level")
    @ApiModelProperty("学历层次：1-高中/中专/技校 2-大专 3-本科 4-硕士研究生 5-博士研究生")
    private Integer educationLevel;

    @TableField("study_type")
    @ApiModelProperty("学历类型：1-普通全日制 2-成人高等教育 3-自学考试 4-网络教育 5-开放教育")
    private Integer studyType;

    @TableField("study_status")
    @ApiModelProperty("学业完成状态：1-毕业 2-结业 3-肄业")
    private Integer studyStatus;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
