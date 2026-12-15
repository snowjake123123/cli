package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 当前设备自动打卡设置响应。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("当前设备自动打卡设置响应")
public class HrAttAutoDeviceSwitchRespVo {

    @ApiModelProperty("设备唯一标识")
    private String deviceId;

    @ApiModelProperty("设备摘要（已拼好的完整展示串，如 iPhone 17 Pro · ***8F2A）")
    private String deviceSummary;

    @ApiModelProperty("自动打卡开关：0关闭 1开启")
    private Integer autoPunchFlag;

    @ApiModelProperty("设备是否已绑定：0否 1是")
    private Integer boundFlag;
}
