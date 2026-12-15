package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmOutsourcingPackingMaterial;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2025-08-22
 */
@Getter
@Setter
public class PmOutsourcingPackingMaterialDetailRespVo extends PmOutsourcingPackingMaterial {

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty("产品缩略图")
    private String pdMainPath;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "产品英文规格")
    private String specsEnName;

    @ApiModelProperty(name = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    @ApiModelProperty(value = "补充规格")
    private String replenishSpecs;

    @ApiModelProperty(value = "包裹编号")
    private String parcelGroupCode;
}
