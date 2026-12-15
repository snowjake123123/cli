package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 系统：菜单-字段配置(SysMenuFieldConfig)表实体类
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Data
@TableName(value = "sys_rule_field_default_hiddle")
@ApiModel(value = "SysRuleFieldDefaultHiddle", description = "系统：默认隐藏字段")
public class SysRuleFieldDefaultHiddle implements Serializable {

    @Serial
    private static final long serialVersionUID = 2610662955047090973L;

    private Long id;

    @ApiModelProperty(value = "字段ID")
    private Long fieldId;

    @ApiModelProperty(value = "字段方案ID")
    private Long schemeId;
}
