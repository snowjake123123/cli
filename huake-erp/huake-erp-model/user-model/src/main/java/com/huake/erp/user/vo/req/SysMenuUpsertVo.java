package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * @author xiaokang
 * @since 2022-12-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysMenuUpsertVo", description = "菜单新增|修改VO")
public class SysMenuUpsertVo {

    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysMenuUpsertVo.menuId}")
    @ApiModelProperty("菜单id")
    private Long menuId;

    /**
     * 菜单的名称
     */
    @NotBlank(message = "{NotBlank.SysMenuUpsertVo.menuName}")
    @Size(max = 50, message = "{Size.SysMenuUpsertVo.menuName}")
    @ApiModelProperty("菜单的名称")
    private String menuName;

    @ApiModelProperty("请求路径")
    private String requestPath;

    /**
     * 父菜单ID
     */
    @NotNull(message = "{NotNull.SysMenuUpsertVo.parentId}")
    @ApiModelProperty("父菜单ID")
    private Long parentId;

    @ApiModelProperty("所有父菜单id,逗号隔开")
    private String parentIds;

    /**
     * 按钮标识
     */
    @ApiModelProperty("按钮标识")
    private String btnFlag;

    /**
     * 顺序
     */
    @ApiModelProperty("顺序")
    private Integer orderNum;

    @ApiModelProperty("是否为外链（0是 1否）")
    private Integer isFrame;

    /**
     * 菜单的类型
     *
     * @see
     */
    @ApiModelProperty("菜单的类型0:目录1:菜单2:按钮")
    private Integer menuType;
    /**
     * 权限标识
     */
    @Size(max = 100, message = "{Size.SysMenuUpsertVo.permission}")
    @ApiModelProperty("权限标识")
    private String permission;

    /**
     * 备注
     */
    @Size(max = 400, message = "{Size.SysMenuUpsertVo.remarks}")
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 删除的标志(0:未删除，1已删除)
     */
    @ApiModelProperty("删除的标志")
    private Integer deleteFlag = NormalDeleteEnum.NORMAL.getKey();

}
