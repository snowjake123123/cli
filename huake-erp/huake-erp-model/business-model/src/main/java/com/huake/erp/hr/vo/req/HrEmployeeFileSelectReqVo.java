package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;
import java.util.Set;

/**
 * @author jiangzc
 * @since 2026-05-20
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "HrEmployeeFileSelectReqVo", description = "员工档案列表查询参数实体类")
public class HrEmployeeFileSelectReqVo {

    @ApiModelProperty("员工状态，1-试用期 2-已转正 3-已离职 4-退休 5-待岗/停工")
    private List<Integer> employeeStatus;

    @ApiModelProperty("组织id")
    private Long orgId;

    // ========== 数据权限相关字段（由Service层注入，前端无需传入）==========

    @ApiModelProperty(value = "是否拥有全部数据权限", hidden = true)
    private Boolean hasAllPermission;

    @ApiModelProperty(value = "数据权限-可见部门IDs", hidden = true)
    private Set<Long> permissionDeptIds;

    @ApiModelProperty(value = "数据权限-可见员工IDs（当前用户作为主管的员工）", hidden = true)
    private Set<Long> permissionEmployeeIds;

    @ApiModelProperty("员工Id")
    private Long employeeId;
}
