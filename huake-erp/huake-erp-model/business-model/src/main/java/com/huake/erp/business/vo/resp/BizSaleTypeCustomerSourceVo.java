package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-12-20
 */

@Setter
@Getter
@ToString
@ApiModel("客户来源饼图反参")
public class BizSaleTypeCustomerSourceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2929840139470475339L;

    @ApiModelProperty(name = "来源渠道")
    private String customerSourceName;

    @ApiModelProperty(name = "订单数量")
    private Integer orderNum = 0;

    @ApiModelProperty(name = "数量占比")
    private BigDecimal orderNumRate;

    @ApiModelProperty(name = "订单金额")
    private BigDecimal orderAmount = BigDecimal.ZERO;

    @ApiModelProperty(name = "金额占比")
    private BigDecimal orderAmountRate;

}
