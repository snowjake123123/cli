package com.huake.erp.business.vo.resp.trace;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-03-12
 */
@Getter
@Setter
public class BizRefundInfoForSaleAfterTraceVo implements Serializable {


    @Serial
    private static final long serialVersionUID = 6337311883739382395L;

    @ApiModelProperty("退款申请单ID")
    private Long billId;

    @ApiModelProperty("退款金额")
    private BigDecimal refundAmount;

    @ApiModelProperty("实际支付金额")
    private BigDecimal actuallyAmount;

    @ApiModelProperty("是否完全退款")
    private Boolean isValid;
}
