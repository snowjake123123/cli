package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 电商订单新增入参
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单新增入参")
public class BizEcommerceOrderAddReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("是否暂存")
    private Boolean isTemp = Boolean.TRUE;

    @Valid
    @NotNull(message = "{NotNull.BizEcommerceOrderAddReqVo.orderBase}")
    @ApiModelProperty("基本信息")
    private BizEcommerceOrderBaseAdd orderBase;

    @Valid
    @ApiModelProperty("产品信息")
    private List<BizEcommerceOrderProductReqVo> orderProducts;

    @Valid
    @ApiModelProperty("费用列表")
    private List<BizEcommerceOrderCostItemReqVo> orderCosts = new ArrayList<>();

    @Valid
    @ApiModelProperty("物流信息")
    private BizEcommerceOrderLogisticsInfoVo logisticsInfo;

    @Valid
    @ApiModelProperty("财务信息")
    private BizEcommerceOrderFinancialInfoVo financialInfo;
}
