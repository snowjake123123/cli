package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 订单价格传输
 *
 * @author heyangyang
 * @since 2023-06-27
 */
@Setter
@Getter
@ToString
public class OrderPriceTransmissionVo implements Serializable {

    /**
     * 对应数据的主键id
     */
    @ApiModelProperty("对应数据的主键id")
    private Long id;

    /**
     * 价格(订单币别价格)
     */
    @ApiModelProperty("价格(订单币别价格)")
    private BigDecimal price;

    /**
     * 价格(人民币 结汇金额)
     */
    @ApiModelProperty("价格(人民币 结汇金额)")
    private BigDecimal exchangeSettlementAmount;

    /**
     * 认领人id
     */
    @ApiModelProperty("认领人id")
    private Long claimantId;

    @ApiModelProperty(value = "提交日期")
    private Date submitTime;
    /**
     * 到账日期
     */
    @ApiModelProperty("到账日期")
    private Date receiveDate;
}
