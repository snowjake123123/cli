package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤组Wi-Fi引用响应。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组Wi-Fi引用响应")
public class HrAttGroupWifiRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("Wi-Fi采集ID（hr_att_wifi.id）")
    private Long wifiId;

    @FieldName("Wi-Fi名称SSID")
    @ApiModelProperty("Wi-Fi名称SSID")
    private String ssid;

    @FieldName("Wi-Fi标识（脱敏）")
    @HrAttLogValue(masked = true)
    @ApiModelProperty("BSSID快照（敏感数据，仅授权链路返回）")
    private String bssid;

    @FieldName("备注")
    @ApiModelProperty("组织级Wi-Fi备注")
    private String remark;
}
