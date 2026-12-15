package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 钉钉成员部门关系表
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@TableName(value = "sys_dingtalk_member_department_rel")
public class SysDingTalkMemberDeptRel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField(value = "tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField(value = "org_id")
    @ApiModelProperty("久火组织ID")
    private Long orgId;

    @TableField(value = "ding_org_id")
    @ApiModelProperty("钉钉组织绑定ID")
    private Long dingOrgId;

    @TableField(value = "member_id")
    @ApiModelProperty("钉钉成员快照ID")
    private Long memberId;

    @TableField(value = "department_id")
    @ApiModelProperty("钉钉部门快照ID")
    private Long departmentId;

    @TableField(value = "main_dept_flag")
    @ApiModelProperty("是否主部门：0否 1是")
    private Integer mainDeptFlag;

    @TableField(value = "dept_leader_flag")
    @ApiModelProperty("是否该部门主管")
    private Integer deptLeaderFlag;

    @TableField(value = "order_no")
    @ApiModelProperty("成员在部门内排序值")
    private Long orderNo;

    @TableField(value = "create_by")
    @ApiModelProperty("创建人")
    private Long createBy;

    @TableField(value = "create_time")
    @ApiModelProperty("创建时间")
    private java.util.Date createTime;

    @TableField(value = "update_by")
    @ApiModelProperty("更新人")
    private Long updateBy;

    @TableField(value = "update_time")
    @ApiModelProperty("更新时间")
    private java.util.Date updateTime;
}
