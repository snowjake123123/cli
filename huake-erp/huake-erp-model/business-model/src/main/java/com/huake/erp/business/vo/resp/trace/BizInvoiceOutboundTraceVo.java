package com.huake.erp.business.vo.resp.trace;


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
 * 销售订单-物流出库跟踪vo
 *
 * @author xiaokang
 * @since 2025-03-05
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizInvoiceOutboundTraceVo", description = "销售订单-物流出库跟踪vo")
public class BizInvoiceOutboundTraceVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;
    /**
     * -----------------出运计划单信息--------------------
     */
    @ApiModelProperty(value = "出运计划单-id")
    private Long invoiceId;

    @ApiModelProperty(value = "出运计划单-单据编号")
    private String billCode;

    @ApiModelProperty(value = "出运计划单-单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "出运计划单-单据状态 1-未完成 2-执行中 3-已完成 5-已作废")
    private Integer billStatus;

    @ApiModelProperty(value = "出运计划单-制单人id")
    private Long createBy;

    @ApiModelProperty(value = "出运计划单-制单人名称")
    private String createName;

    @ApiModelProperty(value = "应发数量")
    private BigDecimal shouldBeCount;

    /**
     * -----------------出库单信息--------------------
     */
    @ApiModelProperty("出库单id")
    private Long outBillId;

    @ApiModelProperty("出库单单据编号")
    private String outBillCode;

    @ApiModelProperty("出库单单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date outBillDate;

    @ApiModelProperty("出库单单据状态 1未出库 3已出库 5已作废")
    private Integer outBillStatus;

    @ApiModelProperty("出库单出运日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date shippingDate;

    @ApiModelProperty("出库单制单人id")
    private Long outBillCreateBy;

    @ApiModelProperty("出库单制单人名称")
    private String outBillCreateName;

    @ApiModelProperty(value = "已发数量")
    private BigDecimal sentCount;

    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;

}

