package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.entity.attendance.HrAttShift;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 业务日期规则解析结果（日期类型与适用班次）。
 *
 * @author lwk
 * @since 2026-09-23
 */
@Getter
@Setter
@ApiModel("考勤业务日期规则")
public class HrAttDayRuleVo {

    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;

    @ApiModelProperty("当天班次，休息日或节假日为空")
    private HrAttShift shift;

    @ApiModelProperty(hidden = true)
    private Boolean groupAssigned;
}
