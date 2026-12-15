package com.huake.erp.model.system.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-10-15
 */
@Getter
@Setter
public class SysScheduleMoveVo implements Serializable {

    @ApiModelProperty("日程id")
    private Long scheduleId;

    @ApiModelProperty("日程时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date calendarTime;
}
