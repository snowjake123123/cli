package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 请假日期班次时刻响应。
 *
 * @author sunxk
 * @since 2026-09-29
 */
@Getter
@Setter
@ApiModel("请假日期班次时刻响应")
public class HrAttLeaveShiftTimeRespVo {

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @ApiModelProperty("开始时刻（开始日期班次的上班时间；休息日、节假日为空）")
    private Date startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @ApiModelProperty("结束时刻（结束日期班次的下班时间，下班跨日时已顺延一天；休息日、节假日为空）")
    private Date endTime;

    @ApiModelProperty("开始日期类型：1工作日 2休息日 3节假日")
    private Integer startDateType;

    @ApiModelProperty("结束日期类型：1工作日 2休息日 3节假日")
    private Integer endDateType;

    @ApiModelProperty("开始日期班次名称，休息日或节假日为空")
    private String startShiftName;

    @ApiModelProperty("结束日期班次名称，休息日或节假日为空")
    private String endShiftName;
}
