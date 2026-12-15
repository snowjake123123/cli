package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 防作弊全局设置响应。
 *
 * <p>组织无配置时返回默认值：总开关与两类判定开启、最多绑定 2 台。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("防作弊全局设置响应")
public class HrAttAntiCheatRespVo {

    @ApiModelProperty("主键ID，无配置时为空")
    private Long id;

    @FieldName("记录疑似作弊打卡总开关")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("记录疑似作弊打卡总开关：0否 1是")
    private Integer enabledFlag;

    @FieldName("他人代打卡判定")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("他人代打卡判定：0否 1是")
    private Integer proxyPunchFlag;

    @FieldName("更换手机打卡判定")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("更换手机打卡判定：0否 1是")
    private Integer changeDeviceFlag;

    @FieldName("同一考勤人员最多可绑定设备数")
    @ApiModelProperty("同一考勤人员最多可绑定设备数，1~10")
    @HrAttLogValue(unit = "台")
    private Integer maxDeviceCount;

    @ApiModelProperty("最近修改时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
