package com.huake.erp.fms.vo.resp.cancel;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 付款单修改/提交校验作废对象
 *
 * @author lwk
 * @date 2024/11/19
 */
@Data
@ApiModel("付款单修改或提交校验作废对象")
public class FmsPaymentBillCancelAmountVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4156171929895815970L;

    @ApiModelProperty("扣减总额")
    private BigDecimal deductionAmount;

    @ApiModelProperty("关联订单")
    private Long orderId;

    @ApiModelProperty("关联订单code")
    private String orderCode;

    @ApiModelProperty("关联订单类型")
    private Integer orderType;

    @ApiModelProperty("是否整体作废 true:是，false:否")
    private Boolean isWholeCancel;
}
