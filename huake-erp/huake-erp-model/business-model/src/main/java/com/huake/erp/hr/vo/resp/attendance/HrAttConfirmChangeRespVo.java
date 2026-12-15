package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 自动撤回失败记录。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmChangeRespVo {
    @ApiModelProperty("变化记录ID")
    private Long id;
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("员工姓名")
    private String employeeName;
    @ApiModelProperty("考勤月份")
    private String statMonth;
    @ApiModelProperty("失败原因错误码")
    private String failReason;
    @ApiModelProperty("重试次数")
    private Integer retryCount;
}
