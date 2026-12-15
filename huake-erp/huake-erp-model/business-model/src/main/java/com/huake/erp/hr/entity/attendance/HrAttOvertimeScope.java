package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤加班规则适用范围（不使用条件组；部门含下级在职人员）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_overtime_scope")
@ApiModel("行政考勤加班规则适用范围（不使用条件组；部门含下级在职人员）")
public class HrAttOvertimeScope implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("加班规则版本行ID（随版本行复制）")
    private Long ruleId;

    @ApiModelProperty("对象类型：1部门 2人员（员工档案ID hr_employee_file_base.id）")
    private Integer objectType;

    @ApiModelProperty("对象ID：部门存 sys_dept.dept_id，人员存 hr_employee_file_base.id（与考勤组范围明细层一致）")
    private Long objectId;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
