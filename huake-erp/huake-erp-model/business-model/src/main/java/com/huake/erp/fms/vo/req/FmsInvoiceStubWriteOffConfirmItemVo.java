package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-18
 */
@Getter
@Setter
public class FmsInvoiceStubWriteOffConfirmItemVo implements Serializable {

    @ApiModelProperty("发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty("关联销项发票id")
    private Long outputInvoiceId;

    @ApiModelProperty("关联单据Id")
    private Long sourceOrderId;

    @ApiModelProperty("关联单据编号")
    private String sourceOrderCode;

    @ApiModelProperty("关联单据类型")
    private Integer sourceOrderType;

    @ApiModelProperty("核销金额")
    private BigDecimal writeOffAmount;

}
