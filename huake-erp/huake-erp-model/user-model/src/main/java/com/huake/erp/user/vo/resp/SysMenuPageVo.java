package com.huake.erp.user.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 菜单分页列表VO对象
 *
 * @author xiaokang
 * @since 2022-11-02
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "SysMenuPageVo", description = "SysMenuPageVo对象")
public class SysMenuPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -845389677322060156L;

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
     * 父菜单ID
     */
    @ApiModelProperty("所有父菜单id,逗号隔开")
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
     * 菜单的类型
     */
    @ApiModelProperty("菜单类型 0:目录1:菜单2:按钮3:页签")
    private Integer menuType;

    /**
     * 顺序
     */
    @ApiModelProperty("顺序")
    private Integer orderNum;

    @ApiModelProperty("请求路径")
    private String requestPath;

    @ApiModelProperty("是否为外链（0是 1否）")
    private Integer isFrame;

    /**
     * 删除的标志(0:未删除，1已删除)
     */
    @ApiModelProperty("删除的标志")
    private Integer deleteFlag;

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

    /**
     * 是否存在字段方案 1-是 0-否
     */
    @ApiModelProperty("是否存在字段方案 1-是 0-否")
    private Integer isHasFieldScheme;

    @ApiModelProperty("是否可以配置 系统制单 查看权限 1-是 0-否")
    private Integer isViewSystemCreatedBill;

    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("真实ID")
    private Long realId;

    @ApiModelProperty("是否隐藏")
    private Boolean isHidden;
}
