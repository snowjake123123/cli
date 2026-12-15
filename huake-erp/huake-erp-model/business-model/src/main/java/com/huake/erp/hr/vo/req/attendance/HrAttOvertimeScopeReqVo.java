package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 加班规则适用范围行请求。
 *
 * <p>{@code objectId} 语义：对象类型 1 部门存 {@code sys_dept.dept_id}；对象类型 2 人员存
 * 员工档案ID（{@code hr_employee_file_base.id}），与考勤组范围明细层一致。
 * 原「对象名称快照」字段已随 {@code hr_att_overtime_scope.object_name} 列一并移除，
 * 名称由查询时实时关联 {@code sys_dept.dept_name} / {@code sys_user.real_name} 带出。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("加班规则适用范围行请求")
public class HrAttOvertimeScopeReqVo {

    @NotNull(message = "{NotNull.HrAttOvertimeScopeReqVo.objectType}")
    @ApiModelProperty("对象类型：1部门 2人员")
    private Integer objectType;

    @ApiModelProperty("对象ID：部门存部门ID，人员存员工档案ID；为空时该行被跳过不落库")
    private Long objectId;
}
