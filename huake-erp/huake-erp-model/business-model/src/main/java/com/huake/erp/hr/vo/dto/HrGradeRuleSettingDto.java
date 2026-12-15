package com.huake.erp.hr.vo.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 职级设置-评估周期DTO
 * 年度/半年/季度三选一（selectedCycle），即时评审独立可共存
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeRuleSettingDto", description = "职级设置-评估周期")
public class HrGradeRuleSettingDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评估周期类型：1-年度，2-半年，3-季度，null-未选择")
    private Integer selectedCycle;

    @ApiModelProperty("窗口期天数（null表示无窗口期选项，仅年度/半年/季度时有效）")
    private Integer windowDays;

    @ApiModelProperty("职级调整要求：1-有窗口期且要求调整，2-仅要求调整，null-不要求调整")
    private Integer requireAdjust;

    @ApiModelProperty("是否启用即时评审（与selectedCycle可共存）")
    private Boolean immediateEnabled;
}
