package com.huake.erp.schedule.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 周期执行日志
 *
 * @author lwk
 * @date 2024/10/08
 */
@Data
public class SysScheduleExecuteCountVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 周期主键id
     */
    @ApiModelProperty("周期主键id")
    private Long scheduleId;

    /**
     * 执行次数
     */
    @ApiModelProperty("执行次数")
    private Long executeCount;
}