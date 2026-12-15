package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 系统字段宽度配置(SysRuleFieldWidth)实体类
 *
 * @author sunxk
 * @since 2023-12-06
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_rule_field_width")
@ApiModel(value = "SysRuleFieldWidth", description = "系统字段宽度配置")
public class SysRuleFieldWidth extends BaseModel {

    @Serial
    private static final long serialVersionUID = 568004726471524603L;


    @ApiModelProperty("id")
    @TableId
    private Long id;

    @ApiModelProperty("菜单id")
    private Long menuId;

    @ApiModelProperty("页面类型 0-列表页 1-新增、编辑页 2-查看页面")
    @NotNull(message = "{NotNull.SysRuleFieldWidth.pageType}")
    private Integer pageType;

    @ApiModelProperty("字段代码")
    @NotBlank(message = "{NotBlank.SysRuleFieldWidth.fieldCode}")
    private String fieldCode;

    @ApiModelProperty("字段宽度")
    @NotNull(message = "{NotNull.SysRuleFieldWidth.fieldWidth}")
    private Integer fieldWidth;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty(hidden = true)
    @TableField(exist = false)
    private Integer deleteFlag;


}

