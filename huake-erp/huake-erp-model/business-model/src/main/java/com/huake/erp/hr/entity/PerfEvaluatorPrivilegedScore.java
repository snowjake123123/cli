package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 特权人增减分信息
 *
 * @author heyangyang
 * @since 2025-03-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_evaluator_privileged_score")
@ApiModel(value = "PerfEvaluatorPrivilegedScore对象", description = "特权人增减分信息")
public class PerfEvaluatorPrivilegedScore implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 绩效评估细则id
    */
    @ApiModelProperty(value = "绩效评估细则id")
    @TableId(value = "privileged_score_id", type = IdType.ASSIGN_ID)
    private Long privilegedScoreId;

    /**
    * 绩效评估人id
    */
    @ApiModelProperty(value = "绩效评估人id")
    @TableField("evaluator_id")
    private Long evaluatorId;

    /**
    * 增減分 0 增分 1 减分
    */
    @ApiModelProperty(value = "增減分 0 增分 1 减分")
    @TableField("score_type")
    private Integer scoreType;

    /**
    * 理由
    */
    @ApiModelProperty(value = "理由")
    @TableField("argument")
    private String argument;

    /**
    * 分值
    */
    @ApiModelProperty(value = "分值")
    @TableField("score")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal score;

    /**
    * 删除标志0：正常，1：删除
    */
    @ApiModelProperty(value = "删除标志0：正常，1：删除")
    @TableField("delete_flag")
    @TableLogic
    private Integer deleteFlag;

    /**
    * 创建人
    */
    @ApiModelProperty(value = "创建人")
    @TableField("create_by")
    private Long createBy;

    /**
    * 创建人姓名
    */
    @ApiModelProperty(value = "创建人姓名")
    @TableField("create_name")
    private String createName;

    /**
    * 创建时间
    */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
    * 更新人
    */
    @ApiModelProperty(value = "更新人")
    @TableField("update_by")
    private Long updateBy;

    /**
    * 更新时间
    */
    @ApiModelProperty(value = "更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;


}
