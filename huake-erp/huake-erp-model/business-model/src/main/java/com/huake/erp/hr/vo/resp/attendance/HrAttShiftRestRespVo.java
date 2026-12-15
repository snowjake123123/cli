package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 班次休息时段响应。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次休息时段响应")
public class HrAttShiftRestRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @FieldName("休息时段序号")
    @ApiModelProperty("休息时段序号")
    private Integer restNo;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @FieldName("休息开始时间")
    @ApiModelProperty("休息开始时间")
    private Date startTime;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @FieldName("休息结束时间")
    @ApiModelProperty("休息结束时间")
    private Date endTime;

    @FieldName("休息结束跨日")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("休息结束跨日：0否 1是")
    private Integer endNextDayFlag;

    @FieldName("计入工作时长")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("计入工作时长：0否 1是")
    private Integer countWorkFlag;
}
