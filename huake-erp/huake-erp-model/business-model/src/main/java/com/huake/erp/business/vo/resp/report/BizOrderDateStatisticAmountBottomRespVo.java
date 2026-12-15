package com.huake.erp.business.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 订单金额趋势分析
 *
 * @author heyangyang
 * @since 2024-11-02
 */
@Getter
@Setter
public class BizOrderDateStatisticAmountBottomRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("日期")
    @JsonFormat(pattern = "yyyy-MM", timezone = "GMT+8")
    private Date date;

    @ApiModelProperty("当前日期金额")
    private BigDecimal amount;

    @ApiModelProperty("同比金额")
    private BigDecimal amountYear;

    @ApiModelProperty("环比金额")
    private BigDecimal amountChain;

    @ApiModelProperty("订单数量")
    private BigDecimal orderCount;

}
