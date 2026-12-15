package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 用户-组织 关联表
 *
 * @author xiaokang
 * @since 2022-12-07
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_user_dept")
public class SysUserDept implements Serializable {

    @Serial
    private static final long serialVersionUID = -6357317065506110758L;

    @NotNull(message = "{NotNull.SysUserDept.userId}")
    @ApiModelProperty("用户ID")
    private Long userId;

    @NotNull(message = "{NotNull.SysUserDept.deptId}")
    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("租户id")
    private Long tenantId;

}
