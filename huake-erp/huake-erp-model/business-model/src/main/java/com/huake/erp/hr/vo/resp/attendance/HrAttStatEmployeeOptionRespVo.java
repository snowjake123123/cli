package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤统计人员筛选候选。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("考勤统计人员候选")
public class HrAttStatEmployeeOptionRespVo {

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("员工工号")
    private String employeeNo;

    @ApiModelProperty("员工姓名")
    private String employeeName;
}
