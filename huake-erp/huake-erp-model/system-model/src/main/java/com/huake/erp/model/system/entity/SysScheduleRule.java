package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 周期组件规则表
 *
 * @author lwk
 * @date 2024/10/09
 */
@Data
@TableName(value = "sys_schedule_rule")
public class SysScheduleRule implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 周期主键id
     */
    @ApiModelProperty("周期主键id")
    @TableId
    private Long scheduleId;

    /**
     * 业务id
     */
    @ApiModelProperty("业务id")
    private Long objectId;

    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型")
    private Integer objectType;

    /**
     * 触发时间
     */
    @ApiModelProperty("触发时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date triggerTime;

    /**
     * 消息提醒时间
     */
    @ApiModelProperty("消息提醒时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date messageTime;

    /**
     * 周期名称
     */
    @ApiModelProperty("周期名称")
    @NotNull(message = "{NotNull.SysScheduleRule.scheduleName}")
    private String scheduleName;

    /**
     * 周期重复类型（0不重复、1每天、2每周、3每月、4每年、5自定义）
     */
    @ApiModelProperty("周期重复类型（0不重复、1每天、2每周、3每月、4每年、5自定义）")
    private Integer scheduleType;

    /**
     * 自定义规则
     */
    @ApiModelProperty("自定义规则")
    private String customRule;

    /**
     * 结束重复类型（0:无限重复, 1:终止于某天, 2:限定次数）
     */
    @ApiModelProperty("结束重复类型（0:无限重复, 1:终止于某天, 2:限定次数）")
    private Integer scheduleEndType;

    /**
     * 重复结束时间（结束重复类型为end）
     */
    @ApiModelProperty("重复结束时间（结束重复类型为end）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date scheduleEndTime;

    /**
     * 限定次数（结束重复类型为limit）
     */
    @ApiModelProperty("限定次数（结束重复类型为limit）")
    private Integer limitCount;

    /**
     * 时区id
     */
    @ApiModelProperty("时区id")
    private Long zoneId;
    /**
     * 时区code
     */
    @ApiModelProperty("时区code")
    private String timeZoneCode;
    /**
     * 是否启用 0启用 1禁用
     */
    @ApiModelProperty("是否启用 0启用 1禁用")
    private Integer enable;
    /**
     * 规则是否有效 0 无效，1 有效
     */
    @ApiModelProperty("是否有效")
    @TableField("is_valid")
    private Integer valid;

    /**
     * 最新的任务id
     */
    @ApiModelProperty("最新的任务id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer lastJobId;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
}
