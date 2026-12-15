package com.huake.erp.wms.vo.resp.declaration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2024-03-06
 */

@Setter
@Getter
@ApiModel("报关合同相关销售订单信息列表")
public class WmsDeclarationContractSaleOrderInfos {

    @ApiModelProperty(value = "销售订单id")
    private Long saleOrderId;

    @ApiModelProperty(value = "销售订单编码")
    private String saleOrderCode;

    @ApiModelProperty(value = "销售订单类型")
    private Integer saleOrderType;

    @ApiModelProperty(value = "销售订单创建人名称")
    private String createUserName;

}
