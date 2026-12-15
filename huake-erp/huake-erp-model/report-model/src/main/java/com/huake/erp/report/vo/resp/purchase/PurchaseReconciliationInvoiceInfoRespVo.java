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
 * 采购对账报表收票信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@ApiModel("采购对账报表收票信息响应实体类")
public class PurchaseReconciliationInvoiceInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -5721843591142635689L;

    @ApiModelProperty("采购订单id")
    private Long purchaseOrderId;

    @ApiModelProperty("采购订单提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("收票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty("制单人")
    private String createName;

    @ApiModelProperty("进项发票id")
    private Long invoiceId;

    @ApiModelProperty("进项发票单号")
    private String invoiceCode;

    @ApiModelProperty("发票状态 1 未完成 2 执行中 3 已完成")
    private Integer invoiceStatus;

    @ApiModelProperty("发票号码")
    private String invoiceNumber;

    @ApiModelProperty("价税合计")
    private BigDecimal invoiceAmount;

    @ApiModelProperty("核销金额")
    private BigDecimal writeOffAmount;

    @ApiModelProperty("币别")
    private String currencyType;

}
