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
 * 行政考勤假期适用人员条件明细（操作符固定为「包含」）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_leave_scope_cond")
@ApiModel("行政考勤假期适用人员条件明细")
public class HrAttLeaveScopeCond implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("假期类型版本行ID（随版本行复制）")
    private Long leaveTypeId;

    @ApiModelProperty("条件组ID")
    private Long groupId;

    @ApiModelProperty("条件类型：1部门 2人员 3角色 4性别")
    private Integer condType;

    @ApiModelProperty("条件值ID（单值，多选拆多行存储）：部门/人员/角色存ID，性别 0男 1女")
    private Long condValue;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
