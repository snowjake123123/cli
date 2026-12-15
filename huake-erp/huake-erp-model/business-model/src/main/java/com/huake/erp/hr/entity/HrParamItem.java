package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @author jiangzc
 * @since 2026-04-14
 */
@Data
@TableName("hr_param_item")
@ApiModel(value = "HR参数配置项定义")
public class HrParamItem {


    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("系统参数ID")
    private Long id;

    @ApiModelProperty("所属模块ID： BizSourceBillTypeEnum")
    private Long moduleId;

    @ApiModelProperty("所属菜单")
    private String menuName;

    @ApiModelProperty("所属菜单国际化key")
    private String menuKey;

    @ApiModelProperty("参数键")
    private String paramKey;

    @ApiModelProperty("设置项参数标题")
    private String paramLabel;

    @ApiModelProperty("设置项参数子标题")
    private String paramSubLabel;

    @ApiModelProperty("设置项类型 0-布尔 1-字符串 2-整数 3-浮点 4-时分 5-百分比 6-开关 7-小数 8-单选 9-下拉 10-多选")
    private Integer paramValueType;

    @ApiModelProperty("参数默认值")
    private String paramDefaultValue;

    @ApiModelProperty("显示顺序")
    private Integer paramSort;
}
