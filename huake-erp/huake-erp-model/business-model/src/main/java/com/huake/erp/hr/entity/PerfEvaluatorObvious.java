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

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 绩效评估人分数表
 *
 * @author heyangyang
 * @since 2024-08-22
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_evaluator_obvious")
@ApiModel(value = "PerfEvaluatorObvious对象", description = "绩效评估人分数表")
public class PerfEvaluatorObvious implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绩效评估人id
     */
    @ApiModelProperty(value = "绩效评估人id")
    @TableId(value = "obvious_id", type = IdType.ASSIGN_ID)
    private Long obviousId;

    /**
     * 绩效评估id
     */
    @ApiModelProperty(value = "绩效评估id")
    @TableField("evaluation_id")
    private Long evaluationId;

    /**
     * 评估人id
     */
    @ApiModelProperty(value = "评估人id")
    @TableField("appraiser_id")
    private Long appraiserId;

    /**
     * 评估人名称
     */
    @ApiModelProperty(value = "评估人名称")
    @TableField(exist = false)
    private String appraiserName;

    /**
     * 等级 0 表示 自评 1 一级评价 2 二级评价 3 三级评价
     */
    @ApiModelProperty(value = "等级 0 表示 自评 1 一级评价 2 二级评价")
    @TableField("level")
    private Integer level;

    /**
     * 绩效设置下标
     */
    @ApiModelProperty(value = "绩效设置下标(获取下个绩效设置做准备) 0 自评 1 一级打分 2 二级打分")
    @TableField("subscript")
    private Integer subscript;

    /**
     * 一级比例
     */
    @ApiModelProperty(value = "一级比例")
    @TableField("primary_proportion")
    private Integer primaryProportion;

    /**
     * 二级比例
     */
    @ApiModelProperty(value = "二级比例")
    @TableField("secondary_proportion")
    private Integer secondaryProportion;

    /**
     * 三级比例
     */
    @ApiModelProperty(value = "三级比例")
    @TableField("tertiary_proportion")
    private Integer tertiaryProportion;

    /**
     * 是否评分 false 否 true 是
     */
    @ApiModelProperty(value = "是否评分 0 未评估 2 已完成 3 已逾期")
    @TableField("evaluation_status")
    private Integer evaluationStatus;

    /**
     * 评分分数
     */
    @ApiModelProperty(value = "评分分数")
    @TableField("score")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal score;

    /**
     * 评分日期
     */
    @ApiModelProperty(value = "评分日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("rating_date")
    private Date ratingDate;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleteFlag;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

}
