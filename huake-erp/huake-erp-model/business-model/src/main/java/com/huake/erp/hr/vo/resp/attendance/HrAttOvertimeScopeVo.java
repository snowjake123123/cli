package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 加班规则范围声明行VO（含实时带出的对象名称）。
 *
 * <p>与考勤组 {@code HrAttGroupScopeVo} 同口径：{@code hr_att_overtime_scope} 不再存对象名称快照，
 * 名称一律由查询时LEFT JOIN {@code sys_dept.dept_name} / {@code sys_user.real_name} 实时带出。</p>
 *
 * @author lwk
 * @since 2026-10-09
 */
@Getter
@Setter
@ApiModel("加班规则范围声明行VO（含对象名称）")
public class HrAttOvertimeScopeVo {

    @ApiModelProperty("声明行ID")
    private Long id;

    @ApiModelProperty("加班规则ID（hr_att_overtime_rule.id）")
    private Long ruleId;

    @ApiModelProperty("对象类型：1部门 2人员")
    private Integer objectType;

    @ApiModelProperty("对象ID：部门存 sys_dept.dept_id，人员存 hr_employee_file_base.id（员工档案ID）")
    private Long objectId;

    @ApiModelProperty("对象名称（联查 sys_dept / sys_user 实时返回，不存快照）")
    private String objectName;
}