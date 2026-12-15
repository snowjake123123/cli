package com.huake.erp.product.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.product.entity.PdBomAuxiliary;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * BOM清单物料信息
 *
 * @author heyangyang
 * @since 2025-07-03
 */

@Getter
@Setter
public class PdBomAuxiliaryDetailRespVo extends PdBomAuxiliary implements Serializable {


    @ApiModelProperty(value = "物料编号")
    private String materialCode;

    @ApiModelProperty(value = "物料编号")
    private String materialSkuCode;

    @ApiModelProperty(value = "缩略图")
    private String mainImg;

    @ApiModelProperty(value = "物料名称")
    private String materialName;

    @ApiModelProperty(value = "物料型号")
    private String  materialModel;

    @ApiModelProperty(value = "物料规格")
    private String materialSpecs;

    @ApiModelProperty(value = "供货商")
    private String supplierName;

    @ApiModelProperty(value = "单位")
    private String materialUnitName;

    @ApiModelProperty(value = "损耗率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal lossRate;

}
