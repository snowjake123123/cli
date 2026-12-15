package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 考勤确认单详情请求。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("考勤确认单详情请求")
public class HrAttConfirmDetailReqVo {

    @NotNull(message = "{NotNull.HrAttConfirmDetailReqVo.confirmId}")
    @ApiModelProperty(value = "确认单ID", required = true)
    private Long confirmId;
}
