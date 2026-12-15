package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * PC 考勤统计人员日明细的动态打卡时段列。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
@ApiModel("PC考勤统计打卡时段列")
public class HrAttStatSegmentColumnRespVo {

    @ApiModelProperty("班次时段序号，从1开始")
    private Integer segmentNo;

    @ApiModelProperty("班次上班应打卡时间，HH:mm；无该节点时为空")
    private String onScheduledTime;

    @ApiModelProperty("班次下班应打卡时间，HH:mm；无该节点时为空")
    private String offScheduledTime;
}
