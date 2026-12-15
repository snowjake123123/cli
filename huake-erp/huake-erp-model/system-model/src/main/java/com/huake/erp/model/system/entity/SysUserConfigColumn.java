package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 用户个性化设置-列配置
 *
 * @author wangkai
 * @since 2023-07-28
 */
@Data
@TableName(value = "sys_user_config_column")
@ApiModel(value = "sysUserConfigColumn", description = "用户个性化设置-列配置")
public class SysUserConfigColumn {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("菜单ID")
    private Long menuId;

    @ApiModelProperty("字段方案ID")
    private Long schemeId;

    @ApiModelProperty("字段ID")
    private Long fieldId;

    @ApiModelProperty("字段代码")
    @TableField(exist = false)
    private String fieldCode;

    @ApiModelProperty("字段名称")
    @TableField(exist = false)
    private String fieldName;

    @ApiModelProperty("别名")
    private String aliasName;

    @ApiModelProperty("对齐方式 left-居左 center-居中 right-居右")
    private String align;

    @ApiModelProperty("是否显示 true-是 false-否")
    private Boolean show;

    @ApiModelProperty("是否冻结列 true-是 false-否")
    private Boolean fixed;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
