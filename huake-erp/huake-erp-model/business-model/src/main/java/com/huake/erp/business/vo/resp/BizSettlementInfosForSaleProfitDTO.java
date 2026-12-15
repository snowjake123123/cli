package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-10-31
 */
@Getter
@Setter
public class BizSettlementInfosForSaleProfitDTO {

    @ApiModelProperty(value = "关联订单ID")
    private Long orderId;

    @ApiModelProperty(value = "关联订单类型：采购3，生产7，内销12，出口13")
    private Integer orderType;

    @ApiModelProperty(value = "结算金额")
    private BigDecimal settlementAmount;

    @ApiModelProperty(value = "结算ID")
    private Long settlementId;

    @ApiModelProperty(value = "货币名称")
    private String currencyName;

    @ApiModelProperty(value = "提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty(value = "销售订单id")
    private Long saleOrderId;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualStandardCurrencyAmount;
}
