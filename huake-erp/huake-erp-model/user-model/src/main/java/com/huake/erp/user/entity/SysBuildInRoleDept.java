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
 * 系统内置角色部门关联信息
 *
 * @author xiaokang
 * @since 2024-10-12
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@TableName("sys_build_in_role_dept")
public class SysBuildInRoleDept implements Serializable {

    @Serial
    private static final long serialVersionUID = -1100167245371945764L;


    @ApiModelProperty("角色ID")
    private Long roleId;

    @ApiModelProperty("部门ID")
    private Long deptId;

}
