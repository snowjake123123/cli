package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-04-21
 */
@Data
@ApiModel(value = "BizSalesReconciliationInvoiceDetailRespVo", description = "销售对账-开票明细")
public class BizSalesReconciliationInvoiceDetailRespVo implements Serializable {


    @Serial
    private static final long serialVersionUID = 8763337456031565316L;


    @ApiModelProperty(value = "开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty(value = "制单人")
    private String createName;

    @ApiModelProperty(value = "销项发票id")
    private String invoiceId;

    @ApiModelProperty(value = "销项发票号")
    private String billCode;

    @ApiModelProperty(value = "发票号码")
    private String invoiceNum;

    @ApiModelProperty(value = "合计金额")
    private BigDecimal invoiceAmount;

    @ApiModelProperty(value = "核销金额")
    private BigDecimal writtenOffAmount;

    @ApiModelProperty(value = "核销销售订单id")
    private Long sourceOrderId;

}
