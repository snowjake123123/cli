package com.huake.erp.schedule.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 周期和任务信息id对应vo
 *
 * @author lwk
 * @date 2024/10/23
 */
@Data
public class ScheduleJobVo {
    /**
     * 周期规则id
     */
    @ApiModelProperty("周期规则id")
    private Long scheduleId;
    /**
     * 任务id
     */
    @ApiModelProperty("任务id")
    private Integer jobId;
}
