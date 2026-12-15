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
@ApiModel(value = "BizSalesReconciliationCollectionDetailRespVo", description = "销售对账-收款明细")
public class BizSalesReconciliationCollectionDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2208106413646405726L;

    @ApiModelProperty(value = "到账日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty(value = "认领人")
    private String claimantName;

    @ApiModelProperty(value = "收款认领单id")
    private Long orderId;

    @ApiModelProperty(value = "收款认领单编码")
    private String orderCode;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "收汇金额")
    private BigDecimal remittanceAmount;

    @ApiModelProperty(value = "收汇手续费")
    private BigDecimal foreignExchangeCollectionFee;

    @ApiModelProperty(value = "收款总额")
    private BigDecimal totalAmountReceived;

    @ApiModelProperty(value = "销售单据id")
    private Long relatedOrderId;

    @ApiModelProperty(value = "销售单据编号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "销售单据类型")
    private Integer sourceOrderType;
}
