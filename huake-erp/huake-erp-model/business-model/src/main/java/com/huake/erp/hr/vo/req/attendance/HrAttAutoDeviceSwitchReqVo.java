package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 当前设备自动打卡设置请求。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("当前设备自动打卡设置请求")
public class HrAttAutoDeviceSwitchReqVo {

    @NotBlank(message = "{NotBlank.HrAttAutoDeviceSwitchReqVo.deviceId}")
    @ApiModelProperty("设备唯一标识")
    private String deviceId;

    @ApiModelProperty("设备名称摘要（设备型号，如 iPhone 17 Pro；新绑定时保存）")
    private String deviceSummary;

    @NotNull(message = "{NotNull.HrAttAutoDeviceSwitchReqVo.autoPunchFlag}")
    @ApiModelProperty("自动打卡开关：0关闭 1开启")
    private Integer autoPunchFlag;
}
