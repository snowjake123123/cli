package com.huake.erp.report.vo.resp.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购对账报表付款信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-22
 */
@Getter
@Setter
@ToString
@ApiModel("采购对账报表付款信息响应实体类")
public class PurchaseReconciliationPaymentInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8820894570432822334L;

    @ApiModelProperty("采购订单id")
    private Long purchaseOrderId;

    @ApiModelProperty("采购订单提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("付款单id")
    private Long paymentBillId;

    @ApiModelProperty("付款单号")
    private String paymentBillCode;

    @ApiModelProperty("付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentDate;

    @ApiModelProperty("付款人")
    private String paymentPerson;

    @ApiModelProperty("付款单金额")
    private BigDecimal paymentAmount;

    @ApiModelProperty("采购订单付款金额")
    private BigDecimal purchasePaymentAmount;

}
