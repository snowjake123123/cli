package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * APP 保存组内 Wi-Fi 打卡配置请求（考勤组维护页 Wi-Fi 打卡，PRD 考勤设置-APP-v2.8 §3.4/§3.5）。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel("APP保存组内Wi-Fi配置请求")
public class HrAttWifiSaveReqVo {

    @NotNull(message = "{NotNull.HrAttWifiSaveReqVo.groupId}")
    @ApiModelProperty("考勤组ID")
    private Long groupId;

    @NotNull(message = "{NotNull.HrAttWifiSaveReqVo.wifiPunchFlag}")
    @ApiModelProperty("Wi-Fi打卡开关：0关闭 1开启")
    private Integer wifiPunchFlag;

    /**
     * 考勤组主档保存 CAS 版本号，取自维护回显的 versionNo。
     *
     * <p>方案 4.4：删除独立 gps_wifi_version_no 后，定位维护与整组保存共用主档 version_no。
     * 期间他人修改了班次或组其他设置，本页提交同样失败并提示刷新——这是已确认接受的
     * 整组冲突边界，前端需按原有冲突提示重新拉取。</p>
     */
    @NotNull(message = "{NotNull.HrAttWifiSaveReqVo.versionNo}")
    @ApiModelProperty("考勤组主档版本号（维护回显返回，保存时原样回传）")
    private Integer versionNo;

    @ApiModelProperty("Wi-Fi引用集合（新增现场采集/复用已有/删除引用）")
    @Valid
    private List<HrAttGroupWifiReqVo> wifis;
}
