package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 销项发票 修改 产品信息入参对象
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Getter
@Setter
@ToString
@ApiModel("销项发票 修改 产品信息入参对象")
public class FmsOutputInvoiceProductUpdateVo {

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.FmsOutputInvoiceProductUpdateVo.id}")
    private Long id;

    /**
     * 销售订单id
     */
    @ApiModelProperty("销售订单id")
    @NotNull(message = "{NotNull.FmsOutputInvoiceProductUpdateVo.orderId}")
    private Long orderId;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("标准品数量")
    private BigDecimal count;

    @ApiModelProperty("赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty("金额（修改时根据前端计算金额进行修改，生成时后端计算）")
    private BigDecimal amount;

    @ApiModelProperty(value = "标准品开票数量")
    private BigDecimal invoicingNum;

    @ApiModelProperty(value = "赠品开票数量")
    private BigDecimal giveawayInvoicingNum;

    @ApiModelProperty("标准品开票单价")
    private BigDecimal billingAmount;

    @ApiModelProperty(value = "赠品开票单价")
    private BigDecimal giveawayBillingAmount;

    @ApiModelProperty("税率展示名称")
    private String taxRateCnName;

    @ApiModelProperty("税率")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.FmsOutputInvoiceProductUpdateVo.taxRate}")
    private BigDecimal taxRate;

    @ApiModelProperty("税额")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.FmsOutputInvoiceProductUpdateVo.taxAmount}")
    private BigDecimal taxAmount;

    @ApiModelProperty("价税合计")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.FmsOutputInvoiceProductUpdateVo.totalPriceTax}")
    private BigDecimal totalPriceTax;

}
