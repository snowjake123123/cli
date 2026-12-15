package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 包装信息
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "PdPackageUpsertVo", description = "包装信息新增/修改")
public class PdPackageUpsertVo implements Serializable {

    /**
     * 净重
     */
    @ApiModelProperty(value = "净重")
    private BigDecimal netWeight;

    /**
     * 净重单位
     */
    @ApiModelProperty(value = "净重单位")
    private String netWeightUnit;

    /**
     * 毛重
     */
    @ApiModelProperty(value = "毛重")
    private BigDecimal grossWeight;

    /**
     * 毛重单位
     */
    @ApiModelProperty(value = "毛重单位")
    private String grossWeightUnit;

    /**
     * 包装净重
     */
    @ApiModelProperty(value = "包装净重")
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
    private BigDecimal packageGrossWeight;

    /**
     * 包装毛重单位
     */
    @ApiModelProperty(value = "包装毛重单位")
    private String packageGrossWeightUnit;

    /**
     * 包装数量
     */
    @ApiModelProperty(value = "包装数量")
    private Integer packageCount;

    /**
     * 包装单位
     */
    @ApiModelProperty(value = "包装单位")
    private String packageUnit;

    /**
     * 长
     */
    @ApiModelProperty(value = "长")
    private BigDecimal length;

    /**
     * 宽
     */
    @ApiModelProperty(value = "宽")
    private BigDecimal width;

    /**
     * 高
     */
    @ApiModelProperty(value = "高")
    private BigDecimal height;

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
    @Size(max = 500, message = "{Size.PdPackageUpsertVo.remarks}")
    private String remarks;

    @ApiModelProperty(value = "关联类型 0spu 1sku")
    private Integer relatedType;

}
