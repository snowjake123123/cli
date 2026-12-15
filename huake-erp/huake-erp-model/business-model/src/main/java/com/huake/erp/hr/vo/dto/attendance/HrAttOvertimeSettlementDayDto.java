package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 加班逐日结算快照。
 *
 * @author sunxk
 * @since 2026-11-04
 */
@Getter
@Setter
@ApiModel("加班逐日结算快照")
public class HrAttOvertimeSettlementDayDto {

    @ApiModelProperty("业务日期，yyyy-MM-dd")
    private String bizDate;

    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;

    /**
     * 当日加班规则中的时长计算方式，旧快照可为空。
     */
    @ApiModelProperty("加班时长计算方式：1按申请时长 2按打卡和申请时段交集 3按打卡时长")
    private Integer calcType;

    @ApiModelProperty("加班时长单位：1天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("按加班单位取整并应用额度后的有效数量；额度截断后不再次取整")
    private BigDecimal durationValue;

    @ApiModelProperty("加班规则每日折算分钟")
    private Integer dayMinutes;

    @ApiModelProperty("当日有效加班分钟，不等于调休入账分钟")
    private Integer validMinutes;

    @ApiModelProperty("实际结算分钟，未结算为空，结算为零时存0")
    private Integer actualMinutes;

    @ApiModelProperty("按打卡计算、复核额度前的分钟，用于判断重算是否需要重新结算")
    private Integer measuredMinutes;

    @ApiModelProperty("本次结算应回扣、但原发放调休已使用或冻结而未能回扣的调休分钟（异常差额，需人工处理）；无缺口为0，未结算为空")
    private Integer pendingDeductMinutes;

    @ApiModelProperty("按打卡交集计算的可计区间，已扣除固定休息；工作日为上班前、班内休息、下班后各段，休息日和节假日为整日，旧快照为空")
    private List<Date[]> eligiblePunchRanges;

    @ApiModelProperty("按实际打卡时长计算时使用的固定休息区间，旧快照为空")
    private List<Date[]> punchRestRanges;

    @ApiModelProperty("交集计算的单日最小分钟")
    private Integer punchMinimumMinutes;

    @ApiModelProperty("交集计算的时长取整方式")
    private Integer punchRoundMode;

    @ApiModelProperty("是否因额度截断；true时允许不足原取整粒度或为0，不再二次取整")
    private Boolean quotaLimited;

    @ApiModelProperty("当日结算方式：1加班费 2转调休 3待员工选择 4仅记录")
    private Integer settleType;

    @ApiModelProperty("目标调休假期类型ID")
    private Long compLeaveTypeId;

    @ApiModelProperty("同单位调休换算比例：1单位加班=X单位调休")
    private BigDecimal compRatio;

    @ApiModelProperty("目标调休假每天折算分钟快照")
    private Integer compUnitMinutes;

    @ApiModelProperty("最终调休分钟，每日四舍五入至整分钟")
    private Integer compMinutes;
}
