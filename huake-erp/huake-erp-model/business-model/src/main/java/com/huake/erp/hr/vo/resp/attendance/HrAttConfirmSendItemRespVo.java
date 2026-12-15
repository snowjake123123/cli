package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 单个人员的发送结果。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmSendItemRespVo {
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("员工档案ID")
    private Long employeeId;
    @ApiModelProperty("员工姓名，供发送结果和失败重试清单展示")
    private String employeeName;
    @ApiModelProperty("是否发送成功")
    private Boolean success;
    @ApiModelProperty("发送失败错误码；成功时为空")
    private Integer errorCode;
    @ApiModelProperty("发送失败原因，按当前请求语言格式化并替换参数；成功时为空")
    private String errorMessage;
}
