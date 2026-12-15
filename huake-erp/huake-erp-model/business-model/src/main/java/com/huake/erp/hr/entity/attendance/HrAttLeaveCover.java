package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 请假覆盖工作时段。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_leave_cover", excludeProperty = {"deleteFlag", "createBy", "updateBy", "updateTime"})
@ApiModel("请假覆盖工作时段")
public class HrAttLeaveCover extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("时段序号")
    private Integer seqNo;

    @ApiModelProperty("业务日期")
    private Date bizDate;

    @ApiModelProperty("覆盖开始时间（含）")
    private Date startTime;

    @ApiModelProperty("覆盖结束时间（不含）")
    private Date endTime;

    @ApiModelProperty("覆盖分钟数")
    private Integer minutes;

    @TableField(exist = false)
    @ApiModelProperty("当日班次工作分钟数，仅用于本次时长折算，不落库")
    private Integer workMinutes;
}
