package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 系统参数配置项(SysParamItem)实体类
 *
 * @author sunxk
 * @since 2023-04-01
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "sys_param_item")
@ApiModel(value = "SysParamItem", description = "系统参数配置项")
public class SysParamItem implements Serializable {

    private static final long serialVersionUID = 742017431816328686L;


    @ApiModelProperty("系统参数id")
    @TableId
    private Long paramId;

    @ApiModelProperty("所属一级模块id")
    private Long moduleId;

    @ApiModelProperty("所属菜单")
    private String menuName;

    @ApiModelProperty("所属菜单国际化key")
    private String menuKey;

    @ApiModelProperty("设置项参数键")
    private String paramKey;

    @ApiModelProperty("设置项参数标题")
    private String paramLabel;

    @ApiModelProperty("设置项参数子标题")
    private String paramSubLabel;

    @ApiModelProperty("设置项类型 0-单选true or false 1-字符串 2-整数 3-浮点型 4-时分格式hh:mm 5-百分比 6-左右滑小开关 7-小数型 8-单选型 9-多选型")
    private Integer paramValueType;

    @ApiModelProperty("设置项参数默认值")
    private String paramDefaultValue;

    @ApiModelProperty("设置项顺序")
    private String paramOrder;


}

