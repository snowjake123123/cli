package com.huake.erp.hr.entity;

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
import java.math.BigDecimal;
import java.util.Date;

/**
 * 职级评估主表
 *
 * @author lwk
 * @since 2026-07-02
 */
@Data
@TableName("hr_grade_evaluation")
@ApiModel(value = "HrGradeEvaluation对象", description = "职级评估主表")
public class HrGradeEvaluation implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("evaluation_code")
    @ApiModelProperty("评估编号")
    private String evaluationCode;

    @TableField("application_id")
    @ApiModelProperty("申请ID")
    private Long applicationId;

    @TableField("total_score")
    @ApiModelProperty("最终评估总分")
    private BigDecimal totalScore;

    @TableField("pass_line")
    @ApiModelProperty("通过线")
    private BigDecimal passLine;

    @TableField("score_type")
    @ApiModelProperty("分制类型（评估生成时冻结）：1-5分制，2-自定义分制")
    private Integer scoreType;

    @TableField("custom_total_score")
    @ApiModelProperty("总分值（评估生成时冻结）：5分制存5，自定义分制存用户配置值")
    private BigDecimal customTotalScore;

    @TableField("enabled_params")
    @ApiModelProperty("可见性参数快照（评估生成时冻结）：如[1,2]，对应HrReviewParamEnum")
    private String enabledParams;

    @TableField("status")
    @ApiModelProperty("状态：0-未评估，1-评估中，2-审批中，3-已通过，4-未通过，5-已关闭")
    private Integer status;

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

    @TableField("finish_date")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("完成时间（通过/不通过时记录）")
    private Date finishDate;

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
