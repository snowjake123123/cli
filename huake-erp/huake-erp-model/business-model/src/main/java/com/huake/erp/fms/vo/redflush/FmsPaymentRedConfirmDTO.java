package com.huake.erp.fms.vo.redflush;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 付款单红冲确认DTO
 *
 * @author kimi
 * @since 2026-06-03
 **/
@Data
@ApiModel(value = "FmsPaymentRedConfirmDTO", description = "付款单红冲确认DTO")
public class FmsPaymentRedConfirmDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "付款单ID")
    private Long paymentBillId;

    @ApiModelProperty(value = "上游申请单ID")
    private Long applyId;

    @ApiModelProperty(value = "前端勾选明细主键集合")
    private List<Long> sourceOrderIds;
}
