package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 电商订单详情返回对象
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单详情返回对象")
public class BizEcommerceOrderDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基础信息")
    private BizEcommerceOrderBaseDetailRespVo orderBase;

    @ApiModelProperty("产品信息")
    private List<BizEcommerceOrderProductRespVo> orderProducts;

    @ApiModelProperty("费用信息")
    private List<BizEcommerceOrderCostItemRespVo> orderCosts;

    @ApiModelProperty("物流信息")
    private BizEcommerceOrderLogisticsInfoRespVo logisticsInfo;

    @ApiModelProperty("运输信息")
    private List<BizEcommerceOutboundTransportRespVo> transportList;

    @ApiModelProperty("财务信息")
    private BizEcommerceOrderFinancialInfoRespVo financialInfo;
}
