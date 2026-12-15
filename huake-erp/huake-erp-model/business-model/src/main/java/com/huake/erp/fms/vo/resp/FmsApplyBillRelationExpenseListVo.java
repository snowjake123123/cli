package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 付款/退款申请单关联订单费用信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-19
 */
@Getter
@Setter
@ToString
@ApiModel("付款/退款申请单关联订单费用信息响应实体类")
public class FmsApplyBillRelationExpenseListVo implements Serializable {
    private static final long serialVersionUID = -5273396929593555148L;

    @ApiModelProperty("费用详情id")
    private Long expenseId;

    @ApiModelProperty("费用名称")
    private String expenseTypeName;

    @ApiModelProperty("付款方式")
    private String paymentMethodName;

    @ApiModelProperty("收款单位")
    private String collectionUnit;

    @ApiModelProperty("金额")
    private BigDecimal amount;

    @ApiModelProperty("备注")
    private String remark;

}
