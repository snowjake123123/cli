package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤统计人员日打卡时段。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("考勤统计打卡时段")
public class HrAttStatSegmentRespVo {

    @ApiModelProperty("时段序号，从1开始")
    private Integer segmentNo;

    @ApiModelProperty("班次上班固定段；slotResult 为固定段结果编码，无该段时为空")
    private HrAttStatPunchNodeRespVo onNode;

    @ApiModelProperty("班次下班固定段；slotResult 为固定段结果编码，无该段时为空")
    private HrAttStatPunchNodeRespVo offNode;
}
