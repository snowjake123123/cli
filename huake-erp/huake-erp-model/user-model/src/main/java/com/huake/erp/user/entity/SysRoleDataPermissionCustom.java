package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 角色菜单数据权限自定义关系表(SysRoleDataPermissionCustom)实体类
 *
 * @author sunxk
 * @since 2023-07-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "sys_role_data_permission_custom")
@ApiModel(value = "SysRoleDataPermissionCustom", description = "角色菜单数据权限自定义关系表")
public class SysRoleDataPermissionCustom implements Serializable {

    @Serial
    private static final long serialVersionUID = -33397731436857203L;

    @ApiModelProperty("id")
    @TableId
    private Long id;

    @ApiModelProperty("数据权限主键")
    private Long permissionId;

    @ApiModelProperty("自定义类型 0部门 1用户")
    private Integer objType;

    @ApiModelProperty("自定义ids")
    private String objIds;

    @ApiModelProperty("自定义ids")
    @TableField(exist = false)
    private List<DownListVo> objList;

    @ApiModelProperty("租户id")
    private Long tenantId;


}

