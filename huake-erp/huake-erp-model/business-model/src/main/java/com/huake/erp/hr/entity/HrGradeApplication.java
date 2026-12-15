package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 职级申请主表
 *
 * @author lwk
 * @since 2026-07-02
 */
@Data
@TableName("hr_grade_application")
@ApiModel(value = "HrGradeApplication对象", description = "职级申请主表")
public class HrGradeApplication implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("application_code")
    @ApiModelProperty("申请编号")
    private String applicationCode;

    @TableField("archive_id")
    @ApiModelProperty("职级档案ID")
    private Long archiveId;

    @TableField("employee_id")
    @ApiModelProperty("申请人ID")
    private Long employeeId;

    @TableField("user_id")
    @ApiModelProperty("员工对应的用户ID（快照）")
    private Long userId;

    @TableField("employee_code")
    @ApiModelProperty("员工编码（快照）")
    private String employeeCode;

    @TableField("employee_name")
    @ApiModelProperty("姓名（快照）")
    private String employeeName;

    @TableField("dept_id")
    @ApiModelProperty("部门ID（快照）")
    private Long deptId;

    @TableField("post_id")
    @ApiModelProperty("岗位ID（快照）")
    private Long postId;

    @TableField("direct_manager_id")
    @ApiModelProperty("直属主管ID（快照）")
    private Long directManagerId;

    @TableField("sub_manager_id")
    @ApiModelProperty("分属主管ID（快照）")
    private Long subManagerId;

    @TableField("entry_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("入职日期（快照）")
    private Date entryDate;

    @TableField("employee_status")
    @ApiModelProperty("员工状态：1-试用期 2-已转正 3-已离职 4-退休 5-待岗/停工（快照）")
    private Integer employeeStatus;

    @TableField("service_years")
    @ApiModelProperty("司龄（快照，保存时计算）")
    private String serviceYears;

    @TableField("application_type")
    @ApiModelProperty("申请类型：1-晋升，2-降级，3-平调")
    private Integer applicationType;

    @ApiModelProperty("当前职级档案中的id")
    @TableField("current_archive_level_id")
    private Long currentArchiveLevelId;

    @TableField("current_level_id")
    @ApiModelProperty("当前职级ID")
    private Long currentLevelId;

    @TableField("current_level_name")
    @ApiModelProperty("当前职级名称（快照）")
    private String currentLevelName;

    @TableField("current_level_full_mark")
    @ApiModelProperty("当前职级代码（快照）")
    private String currentLevelFullMark;

    @TableField("target_level_id")
    @ApiModelProperty("目标职级ID")
    private Long targetLevelId;

    @TableField("target_level_name")
    @ApiModelProperty("目标职级名称（快照）")
    private String targetLevelName;

    @TableField("target_level_full_mark")
    @ApiModelProperty("目标职级代码（快照）")
    private String targetLevelFullMark;

    @TableField("evaluation_cycle")
    @ApiModelProperty("评估周期：1-年度，2-半年，3-季度，4-即时")
    private Integer evaluationCycle;

    @TableField(value = "window_days", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("窗口期天数（null表示无窗口期选项，仅年度/半年/季度时有效）")
    private Integer windowDays;

    @TableField(value = "require_adjust", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("职级调整要求：1-有窗口期且要求调整，2-仅要求调整，null-不要求调整")
    private Integer requireAdjust;

    @TableField("application_reason")
    @ApiModelProperty("申请原因")
    private String applicationReason;

    @TableField("flow_status")
    @ApiModelProperty("审批状态：0-审批中，1-审核通过，2-审核驳回，3-异常关闭，4-未提交，5-已取消，6-空，7-审批拒绝")
    private Integer flowStatus;

    @TableField("instance_id")
    @ApiModelProperty("审批模型ID")
    private Long instanceId;

    @TableField("submit_date")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date submitDate;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField("create_by")
    @ApiModelProperty("创建人")
    private Long createBy;

    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField("update_by")
    @ApiModelProperty("更新人")
    private Long updateBy;

    @TableField("update_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("更新时间")
    private Date updateTime;
}
