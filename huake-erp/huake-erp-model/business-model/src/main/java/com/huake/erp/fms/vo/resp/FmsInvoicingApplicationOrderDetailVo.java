package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.fms.entity.FmsInvoicingOrder;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票申请订单关联数据
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "开票申请订单关联数据")
public class FmsInvoicingApplicationOrderDetailVo extends FmsInvoicingOrder implements Serializable {
    /**
     * 主键id
     */
    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键id")
    private Long orderId;
    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String orderCode;

    /**
     * 源单类型：1-内销订单, 2-出口订单
     */
    @ApiModelProperty(value = "源单类型：12-内销订单")
    private Integer sourceOrderType;


    /**
     * 制单人id
     */
    @ApiModelProperty(value = "制单人id")
    private Long preparedBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String preparedName;

    /**
     * 源单金额
     */
    @ApiModelProperty(value = "源单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "销售订单币别名称")
    private String saleCurrencyName;

    @ApiModelProperty(value = "订单本位币金额")
    private BigDecimal baseCurrencyTotalOrderAmount;

    /**
     * 收款金额
     */
    @ApiModelProperty(value = "收款金额")
    private BigDecimal receiptAmount;

    /**
     * 开票金额
     */
    @ApiModelProperty(value = "开票金额")
    private BigDecimal invoicingAmount;

    /**
     * 本次开票金额
     */
    @ApiModelProperty(value = "本次开票金额")
    private BigDecimal currentInvoicingAmount;
    /**
     * 开票冻结金额
     */
    @ApiModelProperty(value = "开票冻结金额")
    private BigDecimal invoicingFrozenAmount;

    /**
     * 未开票金额 (订单金额 - 开票金额)
     */
    @ApiModelProperty(value = "未开票金额 (订单金额 - 开票金额)")
    private BigDecimal unvoicedAmount;

    /**
     * 可以申请的开票金额 (订单金额 - 开票金额 - 冻结金额)
     */
    @ApiModelProperty(value = "可以申请的开票金额 (订单金额 - 开票金额 - 冻结金额)")
    private BigDecimal invoicingAmountApplied;

    /**
     * 币别
     */
    @ApiModelProperty(value = "币别")
    private String currencyName;
}
