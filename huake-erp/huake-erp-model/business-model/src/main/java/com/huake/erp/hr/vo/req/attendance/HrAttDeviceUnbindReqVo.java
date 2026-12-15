package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 设备解绑请求（单个）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("设备解绑请求")
public class HrAttDeviceUnbindReqVo {

    @NotNull(message = "{NotNull.HrAttDeviceUnbindReqVo.id}")
    @ApiModelProperty("绑定记录ID")
    private Long id;

    @Size(max = 500, message = "{Size.HrAttDeviceUnbindReqVo.reason}")
    @ApiModelProperty("解绑原因，0~500字")
    private String reason;
}
