package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;

/**
 * 系统自定义参数(SysParamSetting)实体类
 *
 * @author sunxk
 * @since 2023-04-01
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_param_setting")
@ApiModel(value = "SysParamSetting", description = "系统自定义参数")
public class SysParamSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = -1858784274512000771L;

    @ApiModelProperty("自定义设置id")
    @TableId
    private Long settingId;

    @ApiModelProperty("设置项key")
    @NotBlank(message = "{NotBlank.SysParamSetting.paramKey}")
    private String paramKey;

    @ApiModelProperty("参数值")
    private String paramValue;

    @ApiModelProperty("组织机构ID")
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @TableField(exist = false)
    private String menuName;

    @TableField(exist = false)
    private String menuKey;

    @TableField(exist = false)
    private String paramLabel;

    @TableField(exist = false)
    private String paramOrder;

    @ApiModelProperty("设置项参数子标题")
    @TableField(exist = false)
    private String paramSubLabel;

    @ApiModelProperty("设置项类型 0-单选true or false 1-输入 ")
    @TableField(exist = false)
    private Integer paramValueType;
}

