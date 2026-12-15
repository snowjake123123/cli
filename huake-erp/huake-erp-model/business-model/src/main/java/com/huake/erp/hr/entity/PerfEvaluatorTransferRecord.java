package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 绩效评估转交记录表
 *
 * @author heyangyang
 * @since 2025-03-08
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_evaluator_transfer_record")
@ApiModel(value = "PerfEvaluatorTransferRecord对象", description = "绩效评估转交记录表")
public class PerfEvaluatorTransferRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 绩效评估转交记录
    */
    @ApiModelProperty(value = "绩效评估转交记录")
    @TableId(value = "transfer_record_id", type = IdType.ASSIGN_ID)
    private Long transferRecordId;

    /**
    * 绩效评估id
    */
    @ApiModelProperty(value = "绩效评估id")
    @TableField("evaluation_id")
    private Long evaluationId;

    /**
    * 等级 0 表示 自评 1 一级评价 2 二级评价 3 三级评价
    */
    @ApiModelProperty(value = "等级 0 表示 自评 1 一级评价 2 二级评价 3 三级评价")
    @TableField("level")
    private Integer level;

    /**
    * 原转交人id
    */
    @ApiModelProperty(value = "原转交人id")
    @TableField("original_reviewer_id")
    private Long originalReviewerId;

    /**
    * 原转交人名称
    */
    @ApiModelProperty(value = "原转交人名称")
    @TableField("original_reviewer_user")
    private String originalReviewerUser;

    /**
    * 原转交人id
    */
    @ApiModelProperty(value = "原转交人id")
    @TableField("reviewer_id")
    private Long reviewerId;

    /**
    * 原转交人名称
    */
    @ApiModelProperty(value = "原转交人名称")
    @TableField("reviewer_user")
    private String reviewerUser;

    /**
    * 操作内容
    */
    @ApiModelProperty(value = "操作内容")
    @TableField("operation_content")
    private String operationContent;

    /**
    * 转交原因
    */
    @ApiModelProperty(value = "转交原因")
    @TableField("reason")
    private String reason;

    /**
    * 创建人
    */
    @ApiModelProperty(value = "创建人")
    @TableField("create_by")
    private Long createBy;

    /**
    * 创建人名称
    */
    @ApiModelProperty(value = "创建人名称")
    @TableField("create_name")
    private String createName;

    /**
    * 创建时间
    */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;


}
