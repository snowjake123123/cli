package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 请假时长试算参数。
 *
 * @author xiaokang
 * @since 2026-09-22
 */
@Getter
@Setter
@ApiModel("请假时长试算参数")
public class HrAttLeaveDurationReqVo {

    @ApiModelProperty(value = "假期类型ID，必填；所有假期按所选类型的计入日期规则试算", required = true)
    @NotNull(message = "{NotNull.HrAttLeaveDurationReqVo.leaveTypeId}")
    private Long leaveTypeId;

    @ApiModelProperty(value = "假期规则版本号，必填；从假期类型接口读取", required = true)
    @NotNull(message = "{NotNull.HrAttLeaveDurationReqVo.versionNo}")
    private Integer versionNo;

    @ApiModelProperty("小时制请假开始时间（yyyy-MM-dd HH:mm）；仅小时制传入")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("小时制请假结束时间，必须晚于开始时间；仅小时制传入")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("天制、半天制请假开始日期（yyyy-MM-dd）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("天制、半天制请假结束日期（yyyy-MM-dd）；天制按包含结束日期计算")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("半天制开始时段：1上午 2下午")
    private Integer startTimeType;

    @ApiModelProperty("半天制结束时段：1上午 2下午")
    private Integer endTimeType;
}
