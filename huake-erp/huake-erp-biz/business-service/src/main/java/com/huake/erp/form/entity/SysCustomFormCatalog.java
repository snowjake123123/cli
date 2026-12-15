package com.huake.erp.form.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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

/**
 * 自定义表单分类表 Entity
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName("sys_custom_form_catalog")
@ApiModel(value = "SysCustomFormCatalog", description = "自定义表单分类表")
public class SysCustomFormCatalog extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键ID")
    private Long id;

    /**
     * 分类名称(如: 人事、行政)
     */
    @ApiModelProperty(value = "分类名称(如: 人事、行政)")
    private String catalogName;

    /**
     * 分类英文名称
     */
    @ApiModelProperty(value = "分类英文名称")
    private String catalogNameEn;

    /**
     * 分类状态 (1:启用 0:禁用)
     */
    @ApiModelProperty(value = "分类状态 (1:启用 0:禁用)")
    private Integer status;

    /**
     * 是否系统默认内置 (1:是 0:否。预置的人事、行政分类不允许被物理删除)
     */
    @ApiModelProperty(value = "是否系统默认内置 (1:是 0:否。预置的人事、行政分类不允许被物理删除)")
    private Integer isSys;

    /**
     * 显示排序号 (用于界面展示和下拉菜单排序)
     */
    @ApiModelProperty(value = "显示排序号 (用于界面展示和下拉菜单排序)")
    private Integer sortOrder;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;
}
