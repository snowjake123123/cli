package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * APP 节点下被更新的失效打卡事实摘要（时间线「被更新事实」）。
 *
 * @author lwk
 * @since 2026-09-23
 */
@Getter
@Setter
@ApiModel("APP节点被更新打卡事实摘要")
public class HrAttPunchUpdatedEventVo {

    @ApiModelProperty("打卡事实ID")
    private Long eventId;

    @ApiModelProperty("事件时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date eventTime;


    @ApiModelProperty("打卡方式：1定位 2Wi-Fi")
    private Integer method;

    @ApiModelProperty("打卡触发方式：1手动 2自动")
    private Integer triggerType;

    @ApiModelProperty("是否外勤打卡：0否 1是")
    private Integer fieldFlag;

    @ApiModelProperty("打卡地点名称")
    private String locationName;

    @ApiModelProperty("无效原因：1已被更新")
    private Integer invalidReasonType;
}
