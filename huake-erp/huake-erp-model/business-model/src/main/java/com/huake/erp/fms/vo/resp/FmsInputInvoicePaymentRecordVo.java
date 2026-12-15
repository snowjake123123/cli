package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-08-29
 */
@Data
@ApiModel(value = "FmsInputInvoicePaymentRecordVo", description = "进项发票-付款记录")
public class FmsInputInvoicePaymentRecordVo {

    @ApiModelProperty("付款单id")
    private Long paymentId;

    @ApiModelProperty("付款单号")
    private String paymentCode;

    @ApiModelProperty("付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentDate;

    @ApiModelProperty("付款状态")
    private Integer paymentStatus;

    @ApiModelProperty("付款金额")
    private BigDecimal paymentAmount;

    @ApiModelProperty("付款币别")
    private String currencyName;

    @ApiModelProperty("备注")
    private String remark;
}
