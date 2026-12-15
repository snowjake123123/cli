package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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

import java.math.BigDecimal;

/**
 * 产品包装信息表
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "pd_package")
@ApiModel(value = "PdPackage对象", description = "产品包装信息表")
public class PdPackage extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "package_id", type = IdType.ASSIGN_ID)
    private Long packageId;

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;

    @ApiModelProperty(value = "包装方式")
    private String packageModes;

    @ApiModelProperty(value = "包装方式英文")
    private String packageEnModes;

    /**
     * 净重
     */
    @ApiModelProperty(value = "单位净重")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal netWeight;

    /**
     * 净重单位
     */
    @ApiModelProperty(value = "单位净重单位")
    private String netWeightUnit;

    /**
     * 毛重
     */
    @ApiModelProperty(value = "单位毛重")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal grossWeight;

    /**
     * 毛重单位
     */
    @ApiModelProperty(value = "单位毛重单位")
    private String grossWeightUnit;

    /**
     * 包装单位
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "包装单位")
    private String packageUnit;

    /**
     * 包装数量
     */
    @ApiModelProperty(value = "内装数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal packageCount;

    @ApiModelProperty(value = "产品计量单位")
    private String meterUnitName;

    /**
     * 包装净重
     */
    @ApiModelProperty(value = "包装净重")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal packageNetWeight;

    /**
     * 包装净重单位
     */
    @ApiModelProperty(value = "包装净重单位")
    private String packageNetWeightUnit;

    /**
     * 包装毛重
     */
    @ApiModelProperty(value = "包装毛重")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal packageGrossWeight;

    /**
     * 包装毛重单位
     */
    @ApiModelProperty(value = "包装毛重单位")
    private String packageGrossWeightUnit;

    /**
     * 长
     */
    @ApiModelProperty(value = "长")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal length;

    /**
     * 宽
     */
    @ApiModelProperty(value = "宽")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal width;

    /**
     * 高
     */
    @ApiModelProperty(value = "高")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal height;

    @ApiModelProperty(value = "体积")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal volume;

    /**
     * 长度单位
     */
    @ApiModelProperty(value = "长度单位")
    private String lengthUnitName;

    /**
     * 体积单位
     */
    @ApiModelProperty(value = "体积单位")
    private String volumeUnitName;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty(value = "关联类型 0spu 1sku")
    private Integer relatedType;

    @ApiModelProperty(value = "排序")
    private Integer sort;


}
