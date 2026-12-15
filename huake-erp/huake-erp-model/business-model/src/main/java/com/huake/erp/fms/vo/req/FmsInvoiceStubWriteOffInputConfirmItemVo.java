package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 进项发票确认核销-核销明细项
 * （对应销项 FmsInvoiceStubWriteOffConfirmItemVo；关联进项发票）
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票确认核销-核销明细项")
public class FmsInvoiceStubWriteOffInputConfirmItemVo implements Serializable {

    @ApiModelProperty("发票存根id")
    private Long invoiceStubId;

    @ApiModelProperty("进项发票id")
    private Long inputInvoiceId;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("核销金额")
    private BigDecimal writeOffAmount;
}
