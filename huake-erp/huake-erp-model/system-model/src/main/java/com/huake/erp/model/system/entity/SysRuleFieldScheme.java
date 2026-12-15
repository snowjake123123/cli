package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 系统-字段方案 表实体类
 *
 * @author wangkai
 * @since 2023-06-28
 */
@Data
@TableName(value = "sys_rule_field_scheme")
@ApiModel(value = "sysRuleFieldScheme", description = "系统-字段方案")
public class SysRuleFieldScheme implements Serializable {

    @Serial
    private static final long serialVersionUID = -4350513813784159372L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "方案类型 1-列表 2-详情 3-其他")
    private Integer schemeType;

    @ApiModelProperty(value = "单据ID")
    private Long billId;

    @ApiModelProperty(value = "字段模块ID 方案类型为其他时必填")
    private Long mdlId;

    @ApiModelProperty(value = "方案标识")
    private String schemeCode;

    @ApiModelProperty(value = "方案名称")
    private String schemeName;

    @ApiModelProperty(value = "菜单ID")
    private Long menuId;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人")
    private Long updateBy;

    @ApiModelProperty(value = "更新人名称")
    private String updateName;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
}

