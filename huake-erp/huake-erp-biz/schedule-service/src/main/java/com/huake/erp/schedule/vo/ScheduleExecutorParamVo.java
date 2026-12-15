package com.huake.erp.schedule.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/** 周期任务的执行参数Vo
 * @author lwk
 * @date 2024/10/11
 */
@Data
public class ScheduleExecutorParamVo {

    /**
     * 周期主键id
     */
    @ApiModelProperty("周期主键id")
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
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date triggerTime;

    /**
     * 结束重复类型（0:无限重复, 1:终止于某天, 2:限定次数）
     */
    @ApiModelProperty("结束重复类型（0:无限重复, 1:终止于某天, 2:限定次数）")
    private Integer scheduleEndType;
}
