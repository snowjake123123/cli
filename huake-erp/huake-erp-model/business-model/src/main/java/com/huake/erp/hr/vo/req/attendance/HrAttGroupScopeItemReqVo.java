package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 考勤组人员范围明细请求。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组人员范围明细请求")
public class HrAttGroupScopeItemReqVo {

    @NotNull(message = "{NotNull.HrAttGroupScopeItemReqVo.objectType}")
    @ApiModelProperty("对象类型：1部门 2人员")
    private Integer objectType;

    @NotNull(message = "{NotNull.HrAttGroupScopeItemReqVo.objectId}")
    @ApiModelProperty("对象ID：部门为部门ID，人员为员工档案ID")
    private Long objectId;
}
