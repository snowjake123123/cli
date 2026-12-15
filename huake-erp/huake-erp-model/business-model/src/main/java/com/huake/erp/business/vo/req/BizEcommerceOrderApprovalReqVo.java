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
 * 电商订单审核/提交单据数据
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单审核/提交单据数据")
public class BizEcommerceOrderApprovalReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Valid
    @NotNull(message = "{NotNull.BizEcommerceOrderApprovalReqVo.orderBase}")
    @ApiModelProperty("基础信息")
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
