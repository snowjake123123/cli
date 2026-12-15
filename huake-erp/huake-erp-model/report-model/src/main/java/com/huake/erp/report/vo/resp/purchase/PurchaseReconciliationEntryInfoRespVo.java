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
 * 采购对账报表入库信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@ApiModel("采购对账报表入库信息响应实体类")
public class PurchaseReconciliationEntryInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1777861780948707703L;

    @ApiModelProperty("采购订单id")
    private Long purchaseOrderId;

    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("制单人")
    private String createName;

    @ApiModelProperty("入库单id")
    private Long entryId;

    @ApiModelProperty("入库单号")
    private String entryCode;

    @ApiModelProperty("产品编码")
    private String productCode;

    @ApiModelProperty("产品名称")
    private String productName;

    @ApiModelProperty("产品类型（入库类型）")
    private Integer productType;

    @ApiModelProperty("订单产品数量")
    private BigDecimal orderAmount;

    @ApiModelProperty("入库产品数量")
    private BigDecimal entryAmount;

    @ApiModelProperty("入库单价")
    private BigDecimal entryPrice;

    @ApiModelProperty("入库成本")
    private BigDecimal entryCost;

}
