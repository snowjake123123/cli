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
 * @since 2024-07-25
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_indicator_appraisal_label")
@ApiModel(value = "PerfIndicatorAppraisalLabel对象", description = "绩效指标考核标准信息表")
public class PerfIndicatorAppraisalLabel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "appraisal_label_id", type = IdType.ASSIGN_ID)
    private Long appraisalLabelId;

    /**
    * 指标id
    */
    @ApiModelProperty(value = "指标id")
    @TableField("indicator_id")
    private Long indicatorId;

    /**
    * 标签颜色;目前使用enum，后期扩展可存RGB
    */
    @ApiModelProperty(value = "标签颜色;目前使用enum，后期扩展可存RGB")
    @TableField("colour")
    private String colour;

    /**
    * 标准描述
    */
    @ApiModelProperty(value = "标准描述")
    @TableField("label")
    private String label;


}
