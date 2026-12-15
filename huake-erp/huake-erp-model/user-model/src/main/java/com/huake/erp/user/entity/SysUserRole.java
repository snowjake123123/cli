package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 用户的和角色关联表
 *
 * @author xiaokang
 * @since 2022-12-26
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_user_role")
public class SysUserRole implements Serializable {

    @Serial
    private static final long serialVersionUID = -4967678551903200917L;
    /**
     * 用户的ID
     */
    @NotNull(message = "{NotNull.SysUserRole.userId}")
    @ApiModelProperty("用户的ID")
    private Long userId;
    /**
     * 角色ID
     */
    @NotNull(message = "{NotNull.SysUserRole.roleId}")
    @ApiModelProperty("角色ID")
    private Long roleId;

    @ApiModelProperty("租户id")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

}
