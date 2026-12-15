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
 * 电商订单费用明细返回对象
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单费用明细返回对象")
public class BizEcommerceOrderCostItemRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("费用明细id")
    private Long id;

    @ApiModelProperty("费用资料id")
    private Long costId;

    @ApiModelProperty("费用名称")
    private String costName;

    @ApiModelProperty("金额")
    private BigDecimal costAmount;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("备注")
    private String remarks;
}
