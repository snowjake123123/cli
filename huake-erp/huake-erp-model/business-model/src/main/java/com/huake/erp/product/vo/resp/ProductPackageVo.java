package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdPackage;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 产品详情页 包装信息返回数据
 *
 * @author heyangyang
 * @since 2023-02-07
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductPackageVo", description = "产品包装信息返回")
public class ProductPackageVo extends PdPackage {

    private static final long serialVersionUID = 1280181771554245632L;

    /**
     * 单位净重
     */
    @ApiModelProperty(value = "单位净重")
    private String netWeightUnitName;

    /**
     * 单位毛重
     */
    @ApiModelProperty(value = "单位毛重")
    private String grossWeightUnitName;

    /**
     * 包装单位
     */
    @ApiModelProperty(value = "包装单位")
    private String packageUnitName;

    /**
     * 包装净重
     */
    @ApiModelProperty(value = "包装净重")
    private String packageNetWeightUnitName;

    /**
     * 包装毛重
     */
    @ApiModelProperty(value = "包装毛重")
    private String packageGrossWeightUnitName;

    /**
     * 长度单位
     */
    @ApiModelProperty(value = "长度单位")
    private String lengthUnitName;

    /**
     * 尺寸单位
     */
    @ApiModelProperty(value = "尺寸单位")
    private String volumeUnitName;

    @ApiModelProperty(value = "关联类型 0spu 1sku")
    private Integer relatedType;

    @ApiModelProperty("编码")
    private String code;

}
