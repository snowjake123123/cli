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
 * 任务状态修改日志表
 *
 * @author lw
 * @date 2024/10/29
 */
@Data
@TableName("co_task_state_log")
@ApiModel(value = "CoTaskStateLog对象", description = "任务状态修改日志表")
public class CoTaskStateLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务状态修改id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("任务状态修改id")
    private Long id;

    /**
     * 任务id
     */
    @ApiModelProperty("任务id")
    private Long taskId;

    /**
     * 任务状态
     */
    @ApiModelProperty("任务状态")
    private Integer taskState;

    /**
     * 开始时间
     */
    @ApiModelProperty("开始时间")
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    /**
     * 结束时间(与下个状态的开始时间一样)
     */
    @ApiModelProperty("结束时间")
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    /**
     * 持续时间(单位min)
     */
    @ApiModelProperty("持续时间(单位min)")
    private Long duration;

    /**
     * 上个状态id
     */
    @ApiModelProperty("上个状态id")
    private Long parentId;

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
