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

import java.io.Serial;
import java.io.Serializable;

/**
 * 绩效指标考核对象关联表
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_indicator_appraisal_object")
@ApiModel(value = "PerfIndicatorAppraisalObject对象", description = "绩效指标考核对象关联表")
public class PerfIndicatorAppraisalObject implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "appraisal_object_id", type = IdType.ASSIGN_ID)
    private Long appraisalObjectId;

    /**
     * 指标id
     */
    @ApiModelProperty(value = "指标id")
    @TableField("indicator_id")
    private Long indicatorId;

    /**
     * 部门或岗位id 根据指标中的类型来判定
     */
    @ApiModelProperty(value = "部门或岗位id 根据指标中的类型来判定")
    @TableField("obj_id")
    private Long objId;


}
