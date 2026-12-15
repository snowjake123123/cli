package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 系统：菜单-字段配置(SysMenuFieldConfig)表实体类
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Data
@TableName(value = "sys_rule_field")
@ApiModel(value = "sysRuleField", description = "系统：字段方案-字段")
public class SysRuleField implements Serializable {

    @Serial
    private static final long serialVersionUID = 2610662955047090973L;

    @ApiModelProperty(value = "字段ID")
    private Long fieldId;

    @ApiModelProperty(value = "字段方案ID")
    private Long schemeId;

    @ApiModelProperty(value = "是否启用配置 1-时, 0-否 未启用的默认展示")
    private Boolean isEnableConfig;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "创建人")
    @JsonIgnore
    private Long createBy;

    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JsonIgnore
    private Date updateTime;

    @ApiModelProperty(value = "更新人")
    @JsonIgnore
    private Long updateBy;

    @ApiModelProperty(value = "更新人名称")
    @JsonIgnore
    private String updateName;
}

