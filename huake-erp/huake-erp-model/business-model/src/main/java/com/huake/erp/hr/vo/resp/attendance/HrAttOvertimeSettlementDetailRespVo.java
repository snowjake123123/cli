package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 加班逐日结算明细。
 *
 * @author sunxk
 * @since 2026-11-04
 */
@Getter
@Setter
@ApiModel("加班逐日结算明细")
public class HrAttOvertimeSettlementDetailRespVo {

    @ApiModelProperty("业务日期，yyyy-MM-dd")
    private String bizDate;

    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;

    @ApiModelProperty("加班时长单位：1天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("按加班单位取整并应用额度后的有效数量；额度截断后不再次取整")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal durationValue;

    @ApiModelProperty("加班规则每日折算分钟")
    private Integer dayMinutes;

    @ApiModelProperty("当日有效加班分钟，不等于调休入账分钟")
    private Integer validMinutes;

    @ApiModelProperty("当日结算方式：1加班费 2转调休 3仅试算待员工选择 4仅记录")
    private Integer settleType;

    @ApiModelProperty("目标调休假期类型ID")
    private Long compLeaveTypeId;

    @ApiModelProperty("同单位调休换算比例：1单位加班=X单位调休")
    @BigDecimalCustomize(scale = 1)
    private BigDecimal compRatio;

    @ApiModelProperty("目标调休假每天折算分钟快照")
    private Integer compUnitMinutes;

    @ApiModelProperty("最终调休分钟，每日四舍五入至整分钟")
    private Integer compMinutes;
}
