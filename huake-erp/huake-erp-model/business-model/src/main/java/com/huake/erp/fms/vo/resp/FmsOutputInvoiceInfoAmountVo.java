package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-12-07
 */
@Getter
@Setter
@ToString
@ApiModel("发票号码已核销金额反参")
public class FmsOutputInvoiceInfoAmountVo {

    @ApiModelProperty("发票号码")
    private String invoiceNum;

    @ApiModelProperty("已核销金额")
    private BigDecimal totalWrittenOffAmount;
}
