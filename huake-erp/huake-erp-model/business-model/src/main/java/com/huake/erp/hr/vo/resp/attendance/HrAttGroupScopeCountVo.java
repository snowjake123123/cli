package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤组人员范围人数统计（按组聚合，列表页人数回填用）。
 *
 * @author lwk
 * @since 2026-09-18
 */
@Getter
@Setter
@ApiModel("考勤组人员范围人数统计")
public class HrAttGroupScopeCountVo {

    @ApiModelProperty("考勤组ID")
    private Long groupId;

    @ApiModelProperty("该组指定范围去重员工数")
    private Long employeeCount;
}