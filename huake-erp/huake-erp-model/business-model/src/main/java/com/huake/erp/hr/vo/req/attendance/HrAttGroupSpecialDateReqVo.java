package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 考勤组特殊日期请求。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组特殊日期请求")
public class HrAttGroupSpecialDateReqVo {

    @NotNull(message = "{NotNull.HrAttGroupSpecialDateReqVo.specialDate}")
    @ApiModelProperty("特殊日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date specialDate;

    @NotNull(message = "{NotNull.HrAttGroupSpecialDateReqVo.dateType}")
    @ApiModelProperty("特殊日期类型：1其他打卡日期 2无需打卡日期")
    private Integer dateType;

    @ApiModelProperty("引用班次ID（hr_att_shift.id，其他打卡日期必填）")
    private Long shiftId;

    @ApiModelProperty("原因")
    private String reason;
}
