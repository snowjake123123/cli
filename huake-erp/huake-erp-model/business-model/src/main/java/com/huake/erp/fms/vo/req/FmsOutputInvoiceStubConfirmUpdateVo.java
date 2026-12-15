package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-18
 */

@Getter
@Setter
public class FmsOutputInvoiceStubConfirmUpdateVo implements Serializable {

    @ApiModelProperty("发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty("价税合计")
    private BigDecimal totalAmount;

    @ApiModelProperty("已核销金额")
    private BigDecimal writtenOffAmount;

    @ApiModelProperty("未核销金额")
    private BigDecimal unwrittenOffAmount;

    @ApiModelProperty("新增的核销明细")
    private List<FmsInvoiceStubWriteOffConfirmItemVo> addWriteOffItemList;

    @ApiModelProperty("解绑的核销明细id")
    private List<Long> delWriteOffDetailIds;
}
