package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 电商订单费用明细入参
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单费用明细入参")
public class BizEcommerceOrderCostItemReqVo implements Serializable {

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

    @ApiModelProperty("备注")
    private String remarks;
}
