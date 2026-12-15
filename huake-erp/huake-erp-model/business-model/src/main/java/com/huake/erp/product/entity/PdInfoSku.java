package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 产品sku实体类
 *
 * @author kimi
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString
@TableName(value = "pd_info_sku")
@ApiModel(value = "PdInfoSku", description = "产品sku表-实体类")
public class PdInfoSku implements Serializable {
    /**
     * ERP逐SKU同步版本，仅由同步登记SQL递增，普通档案更新不得覆盖。
     */
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Long wmsSyncVersion;

    @Serial
    private static final long serialVersionUID = -56821531188755627L;

    @ApiModelProperty("sku_pd_id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long skuPdId;

    @ApiModelProperty("skuCode")
    private String skuPdCode;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;


    @ApiModelProperty("供货商名称")
    private String supplierName;
    /**
     * 供货商类型 0 :主供货商 1：相关供应商 2：生产厂家
     */
    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;
    /**
     * 厂家货号
     */
    @ApiModelProperty("厂家货号")
    private String manufacturerNo;

    @TableField(value = "supply_grade", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("供货等级;1:A级，2:B级，3:C级，4:D级")
    private Integer supplyGrade;
    /**
     * 生产周期
     */
    @ApiModelProperty("生产周期")
    private String productionCycle;
    /**
     * 补充规格
     */
    @ApiModelProperty("补充规格")
    private String replenishSpecs;

    @ApiModelProperty("启用禁用标志")
    private Integer isEnabled;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
}

