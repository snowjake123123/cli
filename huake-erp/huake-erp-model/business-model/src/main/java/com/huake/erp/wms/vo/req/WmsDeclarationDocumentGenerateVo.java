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
public class WmsDeclarationDocumentGenerateVo {

    @ApiModelProperty("基础信息")
    private WmsDeclarationDocumentBaseGenerateVo baseGenerateVo;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationDocumentProductGenerateVo> productGenerateVos;

    @ApiModelProperty("关联销售订单信息（仅出口）")
    private List<Long> saleOrderIds;

    @ApiModelProperty("交易信息")
    private WmsDeclarationDocumentTradeGenerateVo tradeGenerateVo;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
}
