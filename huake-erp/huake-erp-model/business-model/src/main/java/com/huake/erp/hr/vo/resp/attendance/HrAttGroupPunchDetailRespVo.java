package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * APP 考勤组 GPS/Wi-Fi 维护页回显（开关 + 地点/Wi-Fi 引用集合 + 并发凭据，PRD 考勤设置-APP-v2.8 §3.3/§3.4）。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel("APP考勤组GPS/Wi-Fi维护回显")
public class HrAttGroupPunchDetailRespVo {

    @ApiModelProperty("考勤组ID")
    private Long groupId;

    @ApiModelProperty("GPS打卡开关：0关闭 1开启")
    private Integer gpsPunchFlag;

    @ApiModelProperty("Wi-Fi打卡开关：0关闭 1开启")
    private Integer wifiPunchFlag;

    @ApiModelProperty("主表版本号")
    private Integer versionNo;
    @ApiModelProperty("是否存在次日待生效变更：0否 1是")
    private Integer pendingFlag;

    @ApiModelProperty("地点引用列表")
    private List<HrAttGroupPlaceRespVo> places;

    @ApiModelProperty("Wi-Fi引用列表")
    private List<HrAttGroupWifiRespVo> wifis;
}
