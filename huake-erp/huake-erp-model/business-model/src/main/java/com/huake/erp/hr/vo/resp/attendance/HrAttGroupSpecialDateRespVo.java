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
 * 考勤组特殊日期响应。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组特殊日期响应")
public class HrAttGroupSpecialDateRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @FieldName("特殊日期")
    @ApiModelProperty("特殊日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date specialDate;

    @FieldName("特殊日期类型")
    @HrAttLogValue(options = {"1=其他打卡日期", "2=无需打卡日期"})
    @ApiModelProperty("特殊日期类型：1其他打卡日期 2无需打卡日期")
    private Integer dateType;

    @FieldName("引用班次")
    @ApiModelProperty("引用班次ID（hr_att_shift.id）")
    private Long shiftId;

    @FieldName("引用班次名称")
    @ApiModelProperty("引用班次名称（hr_att_shift.shift_name），未引用班次或班次已被删除时为 null")
    private String shiftName;

    @FieldName("班次时间段摘要（如 09:00-18:00）")
    @ApiModelProperty("班次时间段摘要（如 09:00-18:00）")
    private String timeSummary;

    @FieldName("原因")
    @ApiModelProperty("原因")
    private String reason;
}
