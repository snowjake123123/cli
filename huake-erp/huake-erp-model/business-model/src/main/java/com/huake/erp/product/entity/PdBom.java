package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * bom基本信息表
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pd_bom")
@ApiModel(value = "PdBom对象", description = "bom基本信息表")
public class PdBom extends BaseModel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * bom主键id
    */
    @ApiModelProperty(value = "bom主键id")
    @TableId(value = "bom_id", type = IdType.ASSIGN_ID)
    private Long bomId;

    /**
    * bom编码
    */
    @ApiModelProperty(value = "bom编号")
    @TableField("bom_code")
    private String bomCode;

    /**
    * BOM分级 0 成品 1 半成品 2 物料
    */
    @ApiModelProperty(value = "BOM分级 0 成品 1 半成品 2 物料")
    @TableField("bom_grade")
    private Integer bomGrade;

    /**
    * 版本号
    */
    @ApiModelProperty(value = "版本号")
    @TableField("bom_version")
    private String bomVersion;

    /**
    * 0 启用 1 禁用
    */
    @ApiModelProperty(value = "0 启用 1 禁用")
    @TableField("bom_status")
    private Integer bomStatus;

    /**
    * 备注
    */
    @ApiModelProperty(value = "备注")
    @TableField("remarks")
    private String remarks;

    /**
    * 组织ID
    */
    @ApiModelProperty(value = "组织ID")
    @TableField("org_id")
    private Long orgId;


}
