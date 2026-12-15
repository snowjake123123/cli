package com.huake.erp.form.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单权限表 Entity
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("sys_custom_form_auth")
@ApiModel(value = "SysCustomFormAuth", description = "自定义表单权限表")
public class SysCustomFormAuth extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键ID")
    private Long id;

    /**
     * 自定义表单id
     */
    @ApiModelProperty(value = "自定义表单id")
    private Long formId;

    /**
     * 权限类型(1:发起/填报权限 2:维护/管理权限 3:数据查阅权限)
     */
    @ApiModelProperty(value = "权限类型(1:发起/填报权限 2:维护/管理权限 3:数据查阅权限)")
    private Integer authType;

    /**
     * 授权目标类型(USER:指定用户 DEPT:指定部门 ROLE:指定角色 ALL:全员可用)
     */
    @ApiModelProperty(value = "授权目标类型(USER:指定用户 DEPT:指定部门 ROLE:指定角色 ALL:全员可用)")
    private String authTargetType;

    /**
     * 授权目标ID(对应用户ID/部门ID/角色ID)
     */
    @ApiModelProperty(value = "授权目标ID(对应用户ID/部门ID/角色ID)")
    private Long authTargetId;

    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String authCreateName;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}
