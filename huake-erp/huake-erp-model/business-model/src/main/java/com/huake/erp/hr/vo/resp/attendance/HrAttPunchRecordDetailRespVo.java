package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * APP 打卡事实详情响应。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP打卡事实详情响应")
public class HrAttPunchRecordDetailRespVo {

    @ApiModelProperty("打卡事实ID")
    private Long eventId;

    @ApiModelProperty("业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;

    @ApiModelProperty("事件类型")
    private Integer eventType;

    @ApiModelProperty("事件时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date eventTime;


    @ApiModelProperty("是否有效：1有效 2无效")
    private Integer validStatus;

    @ApiModelProperty("无效原因")
    private Integer invalidReasonType;

    @ApiModelProperty("打卡方式")
    private Integer method;

    @ApiModelProperty("位置名称")
    private String locationName;

    @ApiModelProperty("经度")
    private Double longitude;

    @ApiModelProperty("纬度")
    private Double latitude;

    @ApiModelProperty("定位精度")
    private Double locationAccuracy;

    @ApiModelProperty("Wi-Fi BSSID")
    private String wifiBssid;

    @ApiModelProperty("现场照片文件ID")
    private List<Long> photoFileIds;
}
