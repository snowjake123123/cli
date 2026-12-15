package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 报关商品对应进项发票开票数量汇总。
 */
@Getter
@Setter
public class CustomsItemMatchQuantityRespVo {
    @ApiModelProperty("报关商品明细 ID")
    private Long customsItemId;

    @ApiModelProperty("进项发票明细开票数量汇总")
    private BigDecimal invoiceQuantity;
}
