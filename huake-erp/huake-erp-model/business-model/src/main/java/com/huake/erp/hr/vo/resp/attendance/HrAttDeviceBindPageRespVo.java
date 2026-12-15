package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 设备绑定分页列表响应。
 *
 * <p>不返回设备唯一标识 deviceId（敏感字段），仅返回设备摘要。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("设备绑定分页列表响应")
public class HrAttDeviceBindPageRespVo {

    @ApiModelProperty("绑定记录ID")
    private Long id;

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("员工姓名")
    private String userName;

    @ApiModelProperty("在职状态：1在职 2离职；员工任职状态为已离职时返回2，其他返回1")
    private Integer employmentStatus;

    @ApiModelProperty("设备摘要（完整展示串，如 iPhone 17 Pro · ***8F2A）")
    private String deviceSummary;

    @ApiModelProperty("首次绑定时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date bindTime;

    @ApiModelProperty("最近打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastPunchTime;

    /**
     * 设备当前绑定状态，失效和解绑均保留历史证据。
     */
    @ApiModelProperty("绑定状态：1有效 2已失效（离职或用户禁用） 3已解绑")
    private Integer status;

    @ApiModelProperty("解绑时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date unbindTime;
}
