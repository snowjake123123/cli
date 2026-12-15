package com.huake.erp.schedule.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 周期执行日志
 *
 * @author lwk
 * @date 2024/10/08
 */
@Data
@TableName(value = "sys_schedule_execute_log")
public class SysScheduleExecuteLog implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId
    private Long executeId;
    /**
     * 周期主键id
     */
    @ApiModelProperty("周期主键id")
    private Long scheduleId;

    /**
     * 执行时间
     */
    @ApiModelProperty("执行时间")
    private Date executeTime;
}