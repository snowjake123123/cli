package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤详情员工摘要。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("考勤详情员工摘要")
public class HrAttRecordEmployeeRespVo {

    /**
     * 员工档案ID。
     */
    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    /**
     * 组织用户ID，供复用用户头像展示。
     */
    @ApiModelProperty("组织用户ID，供复用用户头像展示")
    private Long userId;

    /**
     * 员工姓名。
     */
    @ApiModelProperty("员工姓名")
    private String employeeName;

    /**
     * 员工工号。
     */
    @ApiModelProperty("员工工号")
    private String employeeNo;
}
