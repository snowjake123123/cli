package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 绩效评估分数细则表
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Getter
@Setter
@TableName("perf_evaluator_obvious_rule")
@ApiModel(value = "PerfEvaluatorObviousRule对象", description = "绩效评估分数细则表")
public class PerfEvaluatorObviousRule implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 绩效评估细则id
     */
    @ApiModelProperty(value = "绩效评估细则id")
    @TableId(value = "obvious_rule_id", type = IdType.ASSIGN_ID)
    private Long obviousRuleId;

    /**
     * 绩效评估人id
     */
    @ApiModelProperty(value = "绩效评估人id")
    @TableField("obvious_id")
    private Long obviousId;

    /**
     * 方案内容信息表Id
     */
    @ApiModelProperty(value = "方案内容信息表Id")
    @TableField("scheme_content_id")
    private Long schemeContentId;

    /**
     * 完成情况
     */
    @ApiModelProperty(value = "完成情况")
    @TableField("complete_description")
    private String completeDescription;

    /**
     * 评分
     */
    @ApiModelProperty(value = "评分")
    @TableField(value = "mark", updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 2)
    private BigDecimal mark;

    /**
     * 最終得分
     */
    @ApiModelProperty(value = "最终得分")
    @TableField(value = "score", updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 2)
    private BigDecimal score;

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
