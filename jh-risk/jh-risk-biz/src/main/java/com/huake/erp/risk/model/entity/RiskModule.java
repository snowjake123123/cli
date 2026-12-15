package com.huake.erp.risk.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 风控-受控模块表(RiskModule)实体类
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_module")
@ApiModel(value = "RiskModule", description = "风控-受控模块表-实体类")
public class RiskModule extends BaseModel {

    @Serial
    private static final long serialVersionUID = 8721039472103847561L;

    /**
     * 受控模块ID
     */
    @ApiModelProperty("受控模块ID")
    @TableId
    @NotNull(message = "受控模块ID不能为空", groups = {UpdateGroup.class})
    private Long moduleId;
    /**
     * 关联菜单ID
     */
    @ApiModelProperty("关联菜单ID(sys_menu.menu_id)")
    @NotNull(message = "关联菜单不能为空")
    private Long menuId;
    /**
     * 模块名称
     */
    @ApiModelProperty("模块名称")
    @NotNull(message = "模块名称不能为空")
    private String moduleName;
    /**
     * 默认日限额，0=不监控
     */
    @ApiModelProperty("默认日限额，0=不监控(短路放行)")
    @NotNull(message = "默认日限额不能为空")
    @Min(value = 0, message = "默认日限额不能小于0")
    private Integer defaultLimit;
    /**
     * 启用状态 0-停用 1-启用
     */
    @ApiModelProperty("启用状态 0-停用 1-启用")
    private Integer enabled;
    /**
     * 强制监控（预留扩展，本期恒0）
     */
    @ApiModelProperty("强制监控(预留扩展，本期恒0)")
    private Integer forceMonitor;
    /**
     * 纳入计数的详情路径，逗号分隔
     */
    @ApiModelProperty("纳入计数的详情路径，逗号分隔")
    private String detailPaths;
    /**
     * 关联菜单接口地址（冗余查询字段，不入库，detailPaths 留空时按此前缀匹配")
     */
    @TableField(exist = false)
    @ApiModelProperty("关联菜单接口地址")
    private String menuPath;
    /**
     * 关联菜单层级深度（冗余查询字段，不入库，用于父子级模块命中时的优先级判定）
     */
    @TableField(exist = false)
    @ApiModelProperty("关联菜单层级深度")
    private Integer menuDepth;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

}
