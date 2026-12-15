package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 生成报关合同入参对象
 *
 * @author jiangzc
 * @since 2023-05-29
 */

@Getter
@Setter
@ToString
@ApiModel("生成报关合同入参对象")
public class WmsDeclarationOrderGenerateVo extends WmsDeclarationDocumentsProduct implements Serializable {
    @Serial
    private static final long serialVersionUID = 8817769843431707598L;

    @ApiModelProperty("征免性质")
    private String exemptionNature;

    @ApiModelProperty("目的国")
    private String destinationCountry;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitNameEn;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitNameSymbol;
}
