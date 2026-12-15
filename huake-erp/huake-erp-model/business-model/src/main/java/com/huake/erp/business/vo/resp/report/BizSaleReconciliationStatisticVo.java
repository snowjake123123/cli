package com.huake.erp.business.vo.resp.report;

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
 * 业务对账统计汇总
 *
 * @author xiaokang
 * @since 2025-03-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BizSaleReconciliationStatisticVo", description = "业务对账统计汇总")
public class BizSaleReconciliationStatisticVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7619249153394351942L;

    @ApiModelProperty(value = "订单金额总数(元)")
    private BigDecimal baseCurrencyTotalAmount = BigDecimal.ZERO;

    @ApiModelProperty("结汇总额(元)")
    private BigDecimal totalExchangeSettlementAmount = BigDecimal.ZERO;

    @ApiModelProperty("供货金额总数(元)")
    private BigDecimal supplyOrderAmount = BigDecimal.ZERO;

    @ApiModelProperty("费用金额总数(元)")
    private BigDecimal expenseOrderAmount = BigDecimal.ZERO;

    @ApiModelProperty(value = "毛利润总数(元)")
    private BigDecimal grossProfit = BigDecimal.ZERO;

    @ApiModelProperty(value = "数据更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date latestUpdateTime;


}
