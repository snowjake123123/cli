package com.huake.erp.business.vo.resp.trace;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购开票通知单跟踪vo
 *
 * @author lwk
 * @date 2025/02/06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizPurchaseTraceInvoiceNotificationVo", description = "采购开票通知单跟踪vo")
public class BizPurchaseTraceInvoiceNotificationVo {
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    private Long invoiceId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String invoiceCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;
    /**
     * 单据状态
     */
    @ApiModelProperty("单据状态")
    private Integer orderStatus;
    /**
     * 申请人
     */
    @ApiModelProperty("申请人")
    private String applicantName;
    /**
     * 申请开票类型
     */
    @ApiModelProperty("申请开票类型 FmsInvoiceTypeEnum: 1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据")
    private Integer billType;
    /**
     * 申请开票金额
     */
    @ApiModelProperty("申请开票金额")
    private BigDecimal applyInvoiceAmount;
}
