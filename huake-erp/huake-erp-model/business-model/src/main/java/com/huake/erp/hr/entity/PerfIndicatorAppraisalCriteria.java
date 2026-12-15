package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 绩效指标考核标准信息表
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_indicator_appraisal_criteria")
@ApiModel(value = "PerfIndicatorAppraisalCriteria对象", description = "绩效指标考核标准信息表")
public class PerfIndicatorAppraisalCriteria implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "appraisal_criteria_id", type = IdType.ASSIGN_ID)
    private Long appraisalCriteriaId;

    /**
    * 指标id
    */
    @ApiModelProperty(value = "指标id")
    @TableField("indicator_id")
    private Long indicatorId;

    /**
    * 标准描述
    */
    @ApiModelProperty(value = "标准描述")
    @TableField("criteria")
    private String criteria;


}
