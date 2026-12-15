package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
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
import java.util.Date;

/**
 * 计划状态修改日志表
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Data
@TableName("co_plan_state_log")
@ApiModel(value = "CoPlanStateLog对象", description = "计划状态修改日志表")
public class CoPlanStateLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 计划状态修改id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("计划状态修改id")
    private Long id;

    /**
     * 计划id
     */
    @ApiModelProperty("计划id")
    private Long planId;

    /**
     * 计划状态
     */
    @ApiModelProperty("计划状态")
    private Integer planState;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    @TableField(fill = FieldFill.INSERT)
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

}
