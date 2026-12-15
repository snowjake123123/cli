package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-04-21
 */
@Data
@ApiModel(value = "BizSalesReconciliationOutBoundDetailRespVo", description = "销售对账-出库明细")
public class BizSalesReconciliationOutBoundDetailRespVo implements Serializable {

    @ApiModelProperty("出库单id")
    private Long billId;

    @ApiModelProperty("出库单日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("制单人id")
    private Long createBy;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("出库单号")
    private String billCode;

    @ApiModelProperty("产品id")
    private String pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品Sku编码")
    private String skuPdCode;

    @ApiModelProperty("产品类型")
    private String pdType;

    @ApiModelProperty("订单产品数量")
    private BigDecimal orderNum;

    @ApiModelProperty("发货产品数量")
    private BigDecimal sendNum;

    @ApiModelProperty("赠品发货数量")
    private BigDecimal giveawayOutboundCount;

    @ApiModelProperty("出库产品数量")
    private BigDecimal outNum;

    @ApiModelProperty("出库销售单价")
    private BigDecimal outSaleUnitPrice;

    @ApiModelProperty("出库销售金额")
    private BigDecimal outSaleAmount;

    @ApiModelProperty("销售订单ID")
    private Long saleOrderId;

    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;
}
