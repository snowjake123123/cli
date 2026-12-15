package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录后获取当前用户菜单信息响应实体类，仅限于登录时返回用户信息使用，其余使用请自行创建对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-17
 */
@Getter
@Setter
@ToString
@ApiModel("登录后获取当前用户菜单信息响应实体类")
public class CurrUserMenuRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8147372189477461210L;

    @ApiModelProperty("菜单的ID")
    private Long menuId;

    @ApiModelProperty("菜单的名称")
    private String menuName;

    @ApiModelProperty("菜单的类型")
    private Integer menuType;

    @ApiModelProperty("权限标识")
    private String permission;

    @ApiModelProperty("是否隐藏")
    private Boolean isHidden;

}
