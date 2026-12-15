package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录后获取当前用户角色信息响应实体类，仅限于登录时返回用户信息使用，其余使用请自行创建对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-17
 */
@Getter
@Setter
@ToString
@ApiModel("登录后获取当前用户角色信息响应实体类")
public class CurrUserRoleRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4345132297035880454L;

    @ApiModelProperty("角色的ID")
    private Long roleId;

    @ApiModelProperty("角色的名称")
    private String roleName;

    @ApiModelProperty("角色编码")
    private String roleCode;

    @ApiModelProperty("角色类型")
    private Integer roleType;

    @ApiModelProperty("所属组织ID")
    private Long orgId;

}
