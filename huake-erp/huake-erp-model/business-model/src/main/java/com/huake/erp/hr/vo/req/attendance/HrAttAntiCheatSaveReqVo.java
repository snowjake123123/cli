package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 防作弊全局设置保存请求。
 *
 * <p>组织级唯一配置，保存后立即对当前组织全部考勤组的新打卡生效。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("防作弊全局设置保存请求")
public class HrAttAntiCheatSaveReqVo {

    @ApiModelProperty("配置ID（旧客户端兼容字段，服务端不采信，按当前组织确定配置）")
    private Long id;

    @NotNull(message = "{NotNull.HrAttAntiCheatSaveReqVo.enabledFlag}")
    @ApiModelProperty("记录疑似作弊打卡总开关：0否 1是")
    private Integer enabledFlag;

    @NotNull(message = "{NotNull.HrAttAntiCheatSaveReqVo.proxyPunchFlag}")
    @ApiModelProperty("他人代打卡判定：0否 1是")
    private Integer proxyPunchFlag;

    @NotNull(message = "{NotNull.HrAttAntiCheatSaveReqVo.changeDeviceFlag}")
    @ApiModelProperty("更换手机打卡判定：0否 1是")
    private Integer changeDeviceFlag;

    @NotNull(message = "{NotNull.HrAttAntiCheatSaveReqVo.maxDeviceCount}")
    @Min(value = 1, message = "{Min.HrAttAntiCheatSaveReqVo.maxDeviceCount}")
    @Max(value = 10, message = "{Max.HrAttAntiCheatSaveReqVo.maxDeviceCount}")
    @ApiModelProperty("同一考勤人员最多可绑定设备数，1~10")
    private Integer maxDeviceCount;
}
