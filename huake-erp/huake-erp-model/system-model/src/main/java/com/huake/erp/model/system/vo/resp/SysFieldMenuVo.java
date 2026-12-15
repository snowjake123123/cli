package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 字段方案所属菜单
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysFieldMenuVo", description = "字段方案所属菜单")
public class SysFieldMenuVo implements Serializable {
    private static final long serialVersionUID = -88550322821661524L;
    /**
     * 菜单的ID
     */
    @ApiModelProperty("菜单的ID")
    private Long menuId;
    /**
     * 菜单的名称
     */
    @ApiModelProperty("菜单的名称")
    private String menuName;
    /**
     * 父菜单ID
     */
    @ApiModelProperty("父菜单ID")
    private Long parentId;
    /**
     * 菜单的类型
     */
    @ApiModelProperty("菜单的类型")
    private Integer menuType;
    /**
     * 顺序
     */
    @ApiModelProperty("顺序")
    private Integer orderNum;
    /**
     * 权限标识
     */
    @ApiModelProperty("权限标识")
    private String permission;
    /**
     * 子菜单集合
     */
    @ApiModelProperty("子菜单集合")
    private List<SysFieldMenuVo> childMenuList;
    /**
     * 字段方案集合
     */
    @ApiModelProperty("字段方案集合")
    private List<SysFieldSchemeVo> schemeList;
}
