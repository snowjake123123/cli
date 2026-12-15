package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 钉钉部门快照表
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@TableName(value = "sys_dingtalk_department")
public class SysDingTalkDepartment implements Serializable {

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

    @TableField(value = "ding_dept_id")
    @ApiModelProperty("钉钉部门ID")
    private Long dingDeptId;

    @TableField(value = "ding_parent_dept_id")
    @ApiModelProperty("钉钉父部门ID")
    private Long dingParentDeptId;

    @TableField(value = "dept_name")
    @ApiModelProperty("钉钉部门名称")
    private String deptName;

    @TableField(value = "create_by")
    @ApiModelProperty("创建人")
    private Long createBy;

    @TableField(value = "create_time")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField(value = "update_by")
    @ApiModelProperty("更新人")
    private Long updateBy;

    @TableField(value = "update_time")
    @ApiModelProperty("更新时间")
    private Date updateTime;
}
