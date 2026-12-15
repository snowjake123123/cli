package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-02-15
 */
@Getter
@Setter
public class FmsInputInvoiceRelationOrderAmountResp implements Serializable {
    @Serial
    private static final long serialVersionUID = -6408805082322054555L;

    @ApiModelProperty("源单Id")
    private Long sourceOrderId;

    @ApiModelProperty("对应单据id已申请金额")
    private BigDecimal amount;
}
