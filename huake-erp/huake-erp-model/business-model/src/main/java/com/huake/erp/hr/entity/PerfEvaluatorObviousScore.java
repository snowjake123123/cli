package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 绩效评估增减分表
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Getter
@Setter
@TableName("perf_evaluator_obvious_score")
@ApiModel(value = "PerfEvaluatorObviousScore对象", description = "绩效评估增减分表")
public class PerfEvaluatorObviousScore implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 绩效评估细则id
    */
    @ApiModelProperty(value = "绩效评估细则id")
    @TableId(value = "obvious_score_id", type = IdType.ASSIGN_ID)
    private Long obviousScoreId;

    /**
    * 绩效评估人id
    */
    @ApiModelProperty(value = "绩效评估人id")
    @TableField("obvious_id")
    private Long obviousId;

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
    @TableField(value = "score", updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 2)
    private BigDecimal score;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(fill = FieldFill.INSERT)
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
    private Date updateTime;


}
