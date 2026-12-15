package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * BOM分页物料数据
 *
 * @author heyangyang
 * @since 2025-07-02
 */

@Getter
@Setter
public class PdBomMaterialPageVo implements Serializable {

    @ApiModelProperty(value = "物料编号")
    private String materialCode;

    @ApiModelProperty(value = "物料名称")
    private String materialName;

    @ApiModelProperty(value = "物料型号")
    private String  materialModel;

    @ApiModelProperty(value = "用量")
    private BigDecimal usage;

    @ApiModelProperty(value = "单位")
    private String materialUnitName;

}
