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
 * 绩效评估转交人信息表
 *
 * @author heyangyang
 * @since 2025-03-08
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_evaluator_transfer_user")
@ApiModel(value = "PerfEvaluatorTransferUser对象", description = "绩效评估转交人信息表")
public class PerfEvaluatorTransferUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 绩效评估转交人id
    */
    @ApiModelProperty(value = "绩效评估转交人id")
    @TableId(value = "transfer_user_id", type = IdType.ASSIGN_ID)
    private Long transferUserId;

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
    * 转交人id
    */
    @ApiModelProperty(value = "转交人id")
    @TableField("user_id")
    private Long userId;

    /**
     * 转交人名称
     */
    @ApiModelProperty(value = "转交人名称")
    @TableField("user_name")
    private String userName;


}
