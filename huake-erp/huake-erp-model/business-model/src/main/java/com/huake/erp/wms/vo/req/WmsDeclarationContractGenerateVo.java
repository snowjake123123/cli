package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 生成报关合同对象
 *
 * @author jiangzc
 * @since 2023-05-26
 */

@Getter
@Setter
@ToString
@ApiModel("生成报关合同入参对象")
public class WmsDeclarationContractGenerateVo {

    @ApiModelProperty("基础信息")
    private WmsDeclarationContractBaseGenerateVo baseGenerateVo;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationContractProductGenerateVo> productGenerateVo;

    @ApiModelProperty("贸易信息")
    private WmsDeclarationContractTradeGenerateVo tradeGenerateVo;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
}
