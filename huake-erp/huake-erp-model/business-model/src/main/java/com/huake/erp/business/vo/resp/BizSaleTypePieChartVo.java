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
@ApiModel("销售类型饼图反参")
public class BizSaleTypePieChartVo implements Serializable {


    @Serial
    private static final long serialVersionUID = 2530243872018391072L;

    @ApiModelProperty(name = "订单类型")
    private String saleTypeStr;

    @ApiModelProperty(name = "订单数量")
    private Integer orderNum;

    @ApiModelProperty(name = "数量占比")
    private BigDecimal orderNumRate;

    @ApiModelProperty(name = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(name = "金额占比")
    private BigDecimal orderAmountRate;

}
