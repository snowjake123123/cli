package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 请假时长试算结果。
 *
 * @author xiaokang
 * @since 2026-09-22
 */
@Getter
@Setter
@ApiModel("请假时长试算结果")
public class HrAttLeaveDurationRespVo {

    /**
     * 申请开始业务日的考勤组版本ID，整段申请仍按各业务日独立选版。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("按班次工作时段扣除不计入工时休息后的分钟数")
    private Integer durationMinutes;

    @ApiModelProperty("结算分钟数；小时制将整单净分钟按配置最小请假时长向上进位，未限制最小时长时按0.5小时进位")
    private Integer settlementMinutes;

    @ApiModelProperty("按durationDisplayUnit展示的结算时长数值；小时制已按最小请假单位向上进位")
    private BigDecimal durationValue;

    @ApiModelProperty("假期配置的申请粒度：1天 2半天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("结果展示单位：1天 3小时；半天制配置返回1天")
    private Integer durationDisplayUnit;

    @ApiModelProperty("按展示单位格式化的请假时长，例如2天、0.5天、3.5小时")
    private String durationText;

    @ApiModelProperty("按班次工作分钟或半日时段规则折算的展示天数")
    private BigDecimal durationDays;
}
