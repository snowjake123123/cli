package com.huake.erp.fms.vo.resp;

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
 * 往来对账列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-08-29
 */
@Getter
@Setter
@ToString
@ApiModel("往来对账列表响应实体类")
public class FmsAccountReconciliationPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -5950459171076898326L;

    @ApiModelProperty("采购订单id")
    private Long purchaseId;

    @ApiModelProperty("订单编号")
    private String purchaseCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date purchaseDate;

    @ApiModelProperty("采购类型")
    private Integer purchaseType;

    @ApiModelProperty("单据状态")
    private Integer purchaseStatus;

    @ApiModelProperty("单据类型")
    private Integer orderType;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("采购金额")
    private BigDecimal purchaseAmount;

    @ApiModelProperty("采购金额(本位币)")
    private BigDecimal purchaseBaseCurrencyAmount;

    @ApiModelProperty("应付日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dueDate;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("付款条件;0：按订单付款，1：指定日期付款，2：按账期付款")
    private Integer paymentClause;

    @ApiModelProperty("付款日期(天)")
    private Integer paymentDateDay;

    @ApiModelProperty("付款日期(月 0：上月 1：本月)")
    private Integer paymentDateMonth;

    @ApiModelProperty("账期 天数")
    private Integer paymentDays;

    @ApiModelProperty("制单人")
    private String createName;

    @ApiModelProperty("入库单id")
    private Long entryId;

    @ApiModelProperty("入库单编号")
    private String entryCode;

    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("付款单id")
    private Long paymentId;

    @ApiModelProperty("付款单编号")
    private String paymentCode;

    @ApiModelProperty("付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentTime;

    @ApiModelProperty("付款人姓名")
    private String paymentByName;

    @ApiModelProperty("应付金额")
    private BigDecimal payableAmount;

    @ApiModelProperty("实付金额")
    private BigDecimal actuallyAmount;

    @ApiModelProperty("实付金额(本位币)")
    private BigDecimal actuallyBaseCurrencyAmount;

    @ApiModelProperty("未付金额")
    private BigDecimal unpaidAmount;

    @ApiModelProperty("进项发票id")
    private Long invoiceId;

    @ApiModelProperty("进项发票编号")
    private String invoiceCode;

    @ApiModelProperty("开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty("开票金额")
    private BigDecimal receiptAmount;

    @ApiModelProperty("未开票金额")
    private BigDecimal pendingAmount;

    @ApiModelProperty("仓库名称")
    private String warehouseName;

    @ApiModelProperty("入库状态")
    private Integer entryStatus;

}
