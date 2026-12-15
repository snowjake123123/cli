package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户自定义系统参数
 *
 * @author xiaokang
 * @since 2023-06-19
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_base_data")
@ApiModel(value = "SysBaseData", description = "用户自定义系统参数-实体类")
public class SysBaseData extends MBaseData {
    private static final long serialVersionUID = 267176675344805883L;

    @ApiModelProperty("是否系统内置 默认否 用户创建的为FALSE 超级管理员创建为 true")
    private Boolean isBuildIn = false;

    @TableField
    private Long tenantId;
}

