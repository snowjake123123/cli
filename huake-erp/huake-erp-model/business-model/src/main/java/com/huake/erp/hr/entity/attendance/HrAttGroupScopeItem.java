package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 考勤组人员范围明细项：存储部门展开后的具体员工数据。
 *
 * @author lwk
 * @since 2026-09-17
 */
@Getter
@Setter
@TableName("hr_att_group_scope_item")
@ApiModel("考勤组人员范围明细项")
public class HrAttGroupScopeItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("关联范围明细ID（hr_att_group_scope.id）")
    private Long groupScopeId;

    @ApiModelProperty("考勤组行ID（冗余，免关联范围声明表按组查询）")
    @TableField(exist = false)
    private Long groupId;

    /**
     * 所属不可变组版本，不冗余稳定组ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("范围用途（冗余）：1需要打卡 2无需打卡")
    private Integer scopeUsage;

    @ApiModelProperty("原始声明类型：1部门 2人员 3全部")
    private Integer objectType;

    @ApiModelProperty("组织用户ID（sys_user.user_id），归属命中与人员反查用")
    private Long userId;

    @ApiModelProperty("员工档案ID（hr_employee_file_base.id）")
    private Long employeeId;

    @ApiModelProperty("主部门ID（hr_employee_file_dept_post.is_main=1 取最小），无主部门为空")
    private Long deptId;

    @ApiModelProperty(value = "创建人ID", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;
}
