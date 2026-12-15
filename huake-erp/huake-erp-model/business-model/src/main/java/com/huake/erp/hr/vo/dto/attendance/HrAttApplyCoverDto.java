package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤申请对打卡节点的覆盖信息。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
public class HrAttApplyCoverDto {

    @ApiModelProperty("申请类型")
    private Integer applyType;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;
}
