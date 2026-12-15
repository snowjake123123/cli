package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售报价单费用信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价单费用信息实体类（cu）")
public class BizSaleQuotationExpenseVo implements Serializable {
    private static final long serialVersionUID = 6422480514987572584L;

    /**
     * 费用id
     */
    @ApiModelProperty("费用id")
    private Long expenseId;
    /**
     * 费用名称
     */
    @ApiModelProperty("费用名称")
    private String expenseName;
    /**
     * 付费方式id
     */
    @ApiModelProperty("付费方式id")
    private Long paymentId;
    /**
     * 付费方式名称
     */
    @ApiModelProperty("付费方式名称")
    private String paymentName;
    /**
     * 收款单位
     */
    @ApiModelProperty("收款单位")
    private String payee;
    /**
     * 金额
     */
    @ApiModelProperty("金额")
    private BigDecimal amount;
    /**
     * 币别
     */
    @ApiModelProperty("币别")
    private String currency;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;

}
