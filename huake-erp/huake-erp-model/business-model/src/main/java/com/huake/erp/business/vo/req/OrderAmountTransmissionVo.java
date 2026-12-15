package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 订单数量传递
 *
 * @author heyangyang
 * @since 2023-05-12
 */
@Setter
@Getter
@ToString
@ApiModel("订单金额传递")
public class OrderAmountTransmissionVo {

    /**
     * 对应数据的主键id
     */
    @ApiModelProperty("对应数据的主键id")
    private Long id;

    /**
     * 金额信息
     */
    @ApiModelProperty("金额信息")
    private BigDecimal amount;

}
