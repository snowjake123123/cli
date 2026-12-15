package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 修改报关合同入参对象
 *
 * @author jiangzc
 * @since 2023-05-26
 */
@Getter
@Setter
@ToString
@ApiModel("修改报关合同入参对象")
public class WmsDeclarationContractUpdateVo {

    @ApiModelProperty("基础信息")
    @Valid
    private WmsDeclarationContractBaseUpdateVo baseUpdateVo;

    @ApiModelProperty("产品信息")
    @Valid
    @NotEmpty(message = "{NotEmpty.WmsDeclarationContractUpdateVo.productUpdateVo}")
    private List<WmsDeclarationContractProductUpdateVo> productUpdateVo;

    @ApiModelProperty("贸易信息")
    @Valid
    private WmsDeclarationContractTradeUpdateVo tradeUpdateVo;

}
