package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * APP 本人打卡事实分页响应。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP本人打卡事实分页响应")
public class HrAttPunchRecordPageRespVo {

    @ApiModelProperty("打卡事实ID")
    private Long eventId;

    @ApiModelProperty("业务日期")
    private Date attendanceDate;

    @ApiModelProperty("事件类型")
    private Integer eventType;

    @ApiModelProperty("事件时间")
    private Date eventTime;


    @ApiModelProperty("是否有效：1有效 2无效")
    private Integer validStatus;

    @ApiModelProperty("打卡方式")
    private Integer method;

    @ApiModelProperty("位置名称")
    private String locationName;
}
