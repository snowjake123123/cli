package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 系统字段宽度配置-用户自定义
 *
 * @author kimi
 * @since 2024-08-06
 **/

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_rule_field_width_user")
@ApiModel(value = "SysRuleFieldWidthUser", description = "系统字段宽度配置-用户自定义")
public class SysRuleFieldWidthUser extends SysRuleFieldWidth {
    private Long userId;

}

