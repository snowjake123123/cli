package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;

/**
 * APP 自动打卡触发请求。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP自动打卡触发请求")
public class HrAttAutoTriggerReqVo {

    @NotBlank(message = "{NotBlank.HrAttAutoTriggerReqVo.deviceId}")
    @ApiModelProperty("设备唯一标识")
    private String deviceId;

    @ApiModelProperty("设备名称摘要（设备型号，如 iPhone 17 Pro）")
    private String deviceSummary;

    @ApiModelProperty("经度")
    private Double longitude;

    @ApiModelProperty("纬度")
    private Double latitude;

    @ApiModelProperty("定位精度，米")
    private Double locationAccuracy;

    @ApiModelProperty("位置名称")
    private String locationName;

    @ApiModelProperty("Wi-Fi名称SSID")
    private String wifiSsid;

    @ApiModelProperty("Wi-Fi设备标识BSSID")
    private String wifiBssid;
}
