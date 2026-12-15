package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2023-03-08
 */
@Getter
@Setter
@ToString
@ApiModel("订单费用信息表新增实体类")
public class BizOrderCostAdd {

    @ApiModelProperty(value = "主键id")
    private Long id;
    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long orderId;
    /**
     * 订单类型;0 内销 1 外销
     */
    @ApiModelProperty(value = "订单类型", notes = "0 内销 1 外销")
    private int orderType;
    /**
     * 费用id
     */
    @ApiModelProperty(value = "费用id")
    private Long costId;
    /**
     * 费用名称
     */
    @ApiModelProperty(value = "费用名称")
    private String costName;
    /**
     * 付费方式id
     */
    @ApiModelProperty(value = "付费方式id")
    private Long paymentMethodId;
    /**
     * 付费方式名称
     */
    @ApiModelProperty(value = "付费方式名称")
    private String paymentMethodName;
    /**
     * 收款单位(当前组织名称)
     */
    @ApiModelProperty(value = "收款单位(当前组织名称)")
    private String collectionUnit;
    /**
     * 金额
     */
    @ApiModelProperty(value = "金额")
    private BigDecimal amount;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

}
