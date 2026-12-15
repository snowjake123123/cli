package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤统计部门筛选候选。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("考勤统计部门候选")
public class HrAttStatDeptOptionRespVo {

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("父部门ID")
    private Long parentId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("部门编码")
    private String deptCode;

    @ApiModelProperty("是否可选；仅作路径的祖先为否")
    private Boolean selectable;
}
