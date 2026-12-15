package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 员工当前有效考勤组与员工信息。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel("员工当前有效考勤组归属")
public class HrAttScopeOwnerVo {

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("员工工号")
    private String employeeNo;

    @ApiModelProperty("主部门ID")
    private Long deptId;

    @ApiModelProperty("主部门名称")
    private String deptName;

    @ApiModelProperty("唯一命中的当前生效考勤组ID，未归组时为空")
    private Long groupId;

    @ApiModelProperty("是否需要打卡：0否 1是")
    private Boolean needPunch;
}
