package com.huake.erp.business.vo.resp.trace;

import com.huake.erp.business.vo.resp.BizPurchasePaymentListVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author lwk
 */
@Getter
@Setter
public class BizPurchasePaymentRespVo {

    @ApiModelProperty("订单总额")
    private BigDecimal orderAmount;

    @ApiModelProperty("待付总额")
    private BigDecimal unPaymentAmount;

    @ApiModelProperty("实付总额")
    private BigDecimal paymentAmount;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("付款申请和付款单列表")
    List<BizPurchasePaymentListVo> purchasePaymentList;
}
