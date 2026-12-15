package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 员工年假或调休余额。
 *
 * @author xiaokang
 * @since 2026-09-22
 */
@Getter
@Setter
@ApiModel("员工年假调休余额")
public class HrAttLeaveBalanceRespVo {

    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    @ApiModelProperty("假期名称")
    private String leaveName;

    @ApiModelProperty("假期模板类型：2年假 5调休假")
    private Integer templateType;

    @ApiModelProperty("余额单位：1天 2半天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("展示单位")
    private String unitLabel;

    @ApiModelProperty("剩余分钟数，供后端精确校验")
    private Integer remainMinutes;

    @ApiModelProperty("剩余数量，按假期单位换算")
    private BigDecimal remainValue;

    @ApiModelProperty("是否限额：0否 1是；产假/产检假固定不限额，调休假固定限额")
    private Integer limitFlag;
}
