package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 角色-部门关系
 *
 * @author xiaokang
 * @since 2024-10-12
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_role_dept")
public class SysRoleDept implements Serializable {

    @Serial
    private static final long serialVersionUID = -6357317065506110758L;

    @ApiModelProperty("角色ID")
    private Long roleId;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;

}
