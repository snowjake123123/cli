package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;

/**
 * 考勤组Wi-Fi引用请求（二选一：wifiId 引用组织级已有采集，或 wifiId 为空携带现场采集信息）。
 *
 * <p>PC 无新增 Wi-Fi 入口仅传 wifiId；APP 现场采集时 wifiId 为空，
 * 携带 ssid/bssid/remark，保存时先 upsert 采集行再建立本组引用。</p>
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组Wi-Fi引用请求")
public class HrAttGroupWifiReqVo {

    @ApiModelProperty("Wi-Fi采集ID（引用已有采集时必填；现场采集新增时为空）")
    private Long wifiId;

    @Size(min = 1, max = 128, message = "{Size.HrAttGroupWifiReqVo.ssid}")
    @ApiModelProperty("Wi-Fi名称SSID（现场采集新增时必填）")
    private String ssid;

    @ApiModelProperty("Wi-Fi设备标识BSSID（现场采集新增时必填，格式 00:11:22:33:44:55；同组织去重，冲突覆盖采集）")
    private String bssid;

    @ApiModelProperty("备注（现场采集新增时选填）")
    private String remark;
}