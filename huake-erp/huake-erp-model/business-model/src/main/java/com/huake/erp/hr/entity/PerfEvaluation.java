package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 绩效被考核人信息表
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("perf_evaluation")
@ApiModel(value = "PerfEvaluation对象", description = "绩效被考核人信息表")
public class PerfEvaluation extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绩效评估id
     */
    @ApiModelProperty(value = "绩效评估id")
    @TableId(value = "evaluation_id", type = IdType.ASSIGN_ID)
    private Long evaluationId;

    /**
     * 绩效评估编码
     */
    @ApiModelProperty(value = "绩效评估编码")
    @TableField("evaluation_code")
    private String evaluationCode;

    /**
     * 绩效评估名称
     */
    @ApiModelProperty(value = "考核主题")
    @TableField("evaluation_name")
    private String evaluationName;

    /**
     * 绩效设置快照id
     */
    @ApiModelProperty(value = "绩效设置快照id")
    @TableField("snapshot_id")
    private Long snapshotId;

    /**
     * 方案id
     */
    @ApiModelProperty(value = "方案id")
    @TableField("scheme_id")
    private Long schemeId;

    /**
     * 被考核人id
     */
    @ApiModelProperty(value = "被考核人id")
    @TableField("assessor_id")
    private Long assessorId;

    /**
     * 绩效评估状态
     */
    @ApiModelProperty(value = "绩效评估状态 0 未评估 1 评估中 2 已评估 3 已逾期 4 已确认 5 已归档 6 已作废")
    @TableField("evaluation_status")
    private Integer evaluationStatus;

    /**
     * 评估人主键id
     */
    @ApiModelProperty(value = "评估人主键id")
    @TableField("obvious_id")
    private Long obviousId;

    /**
     * 评估人id
     */
    @ApiModelProperty(value = "评估人id")
    @TableField("appraiser_id")
    private Long appraiserId;

    /**
     * 岗位名称
     */
    @ApiModelProperty(value = "岗位名称")
    @TableField("post_name")
    private String postName;

    /**
     * 部门名称
     */
    @ApiModelProperty(value = "部门名称")
    @TableField("dept_name")
    private String deptName;

    /**
     * 截止日期(根据自评人/评分人动态变化)
     */
    @ApiModelProperty(value = "截止日期(根据自评人/评分人动态变化)")
    @TableField("failure_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date failureDate;

    /**
     * 截止日期(根据自评人/评分人动态变化)
     */
    @ApiModelProperty(value = "评估日期(首个评分人提交之后日期不会改变)")
    @TableField("evaluation_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date evaluationDate;

    /**
     * 完成日期
     */
    @ApiModelProperty(value = "完成日期")
    @TableField(value = "complete_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date completeDate;

    /**
     * 考核成绩((自评*占比+评分人*占比) + 增减分)
     */
    @ApiModelProperty(value = "考核成绩((自评*占比+评分人*占比) + 增减分)")
    @TableField("examine_score")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal examineScore;

    /**
     * 基础得分(自评*占比+评分人*占比)
     */
    @ApiModelProperty(value = "基础得分(自评*占比+评分人*占比)")
    @TableField("basic_score")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal basicScore;

    /**
     * 绩效设置人员： true 设置的评分人员信息 false 取自定义设置的评分人员信息
     */
    @ApiModelProperty(value = "绩效设置人员： true 设置的评分人员信息 false 取自定义设置的评分人员信息")
    @TableField("is_performance_setting")
    private Boolean performanceSetting;

    /**
     * 考核系数
     */
    @ApiModelProperty(value = "考核系数")
    @TableField("examine_coefficient")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal examineCoefficient;

    /**
     * 考核等级
     */
    @ApiModelProperty(value = "考核等级")
    @TableField("examine_level")
    private String examineLevel;

    /**
     * 申诉状态： 0 未申诉 1 申诉中 2 已申诉
     */
    @ApiModelProperty(value = "申诉状态： 0 未申诉 1 申诉中 2 已申诉")
    @TableField("appeal_status")
    private Integer appealStatus;

    /**
     * 是否存在逾期 false 否 true 是
     */
    @ApiModelProperty(value = "是否存在逾期 false 否 true 是")
    @TableField("is_exists_overdue")
    private Boolean existsOverdue;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

}
