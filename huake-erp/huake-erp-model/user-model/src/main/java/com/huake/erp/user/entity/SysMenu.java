package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 菜单权限表
 *
 * @author xiaokang
 * @since 2022-12-02
 */

@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_menu")
public class SysMenu implements Serializable {

    @Serial
    private static final long serialVersionUID = 1527073803226907782L;
    /**
     * 菜单的ID
     */
    @ApiModelProperty("菜单的ID")
    @TableId(value = "menu_id", type = IdType.ASSIGN_ID)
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
     * 父菜单ID
     */
    @ApiModelProperty("所有父菜单id,逗号隔开")
    @TableField("parent_ids")
    private String parentIds;

    /**
     * 按钮标识
     */
    @ApiModelProperty("按钮标识")
    private String btnFlag;

    /**
     * 按钮类型
     */
    @ApiModelProperty("按钮类型 1-基础按钮 2-高级按钮")
    private Integer btnType;
    /**
     * 顺序
     */
    @ApiModelProperty("顺序")
    private Integer orderNum;
    /**
     * 菜单的类型
     */
    @ApiModelProperty("菜单的类型")
    private Integer menuType;

    /**
     * 权限标识
     */
    @ApiModelProperty("权限标识")
    private String permission;

    /**
     * 是否动态数据权限 1-是 0-否
     */
    @ApiModelProperty("是否动态数据权限 1-是 0-否")
    private Integer isDynamicDataScope;

    private Boolean isFieldConfig;

    @ApiModelProperty("是否可以配置 系统制单 查看权限 1-是 0-否")
    private Boolean isViewSystemCreatedBill;

    @ApiModelProperty("是否为外链（0是 1否）")
    private Integer isFrame;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("请求路径")
    private String requestPath;


    @ApiModelProperty("删除标志")
    @TableField(fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleteFlag;

    @ApiModelProperty("创建人")
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("更新人")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
    /**
     * 子菜单
     */
    @TableField(exist = false)
    private List<SysMenu> childMenu;

    @ApiModelProperty("是否隐藏")
    private Boolean isHidden;
}
