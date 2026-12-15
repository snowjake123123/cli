package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 一项待生效的考勤确认底稿差异。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmRevisionItemRespVo {
    @ApiModelProperty("员工档案ID，与预览分页员工ID一致")
    private Long employeeId;
    @ApiModelProperty("员工工号")
    private String employeeNo;
    @ApiModelProperty("员工姓名")
    private String employeeName;
    @ApiModelProperty("业务日期")
    private Date bizDate;
    @ApiModelProperty("字段编码")
    private String itemCode;
    @ApiModelProperty("原值，小时")
    private String oldHours;
    @ApiModelProperty("新值，小时")
    private String newHours;
    @ApiModelProperty("修订说明")
    private String reason;
}
