package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author xiaokang
 * @since 2022-12-02
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_role")
public class SysRole extends BaseModel {

    @Serial
    private static final long serialVersionUID = -8883188942633163393L;

    @ApiModelProperty("角色的ID")
    @TableId
    private Long roleId;

    @ApiModelProperty("角色的名称")
    private String roleName;

    @ApiModelProperty("角色编码")
    private String roleCode;

    @ApiModelProperty("内置角色ID")
    private Long buildInRoleId;

    /**
     * @see com.huake.erp.user.enums.RoleTypeEnum
     */
    @ApiModelProperty("角色类型")
    private Integer roleType;

    @ApiModelProperty("角色状态0：启用，1：未启用")
    private Integer roleStatus;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("组织id")
    private Long orgId;
}
