package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-03
 */

@Data
@ApiModel("开票申请-单张源单卡片入参")
public class FmsInvoiceApplicationSourceCardDTO implements Serializable {

    // 卡片顶部源单基础信息
    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单据编号（出口/内销订单号）", required = true)
    @NotBlank(message = "{NotBlank.FmsInvoiceApplicationSourceCardDTO.sourceOrderNo}")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单类型：12内销订单 13出口订单", required = true)
    @NotNull(message = "{NotNull.FmsInvoiceApplicationSourceCardDTO.sourceOrderType}")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "销售订单版本")
    @NotNull(message = "{NotBlank.FmsInvoiceApplicationSourceCardDTO.sourceOrderVersion}")
    private Integer sourceOrderVersion;

    @ApiModelProperty(value = "制单人")
    private Long sourceCreatorId;

    @ApiModelProperty(value = "制单人")
    private String sourceCreatorName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "订单币种")
    private String orderCurrency;

    @ApiModelProperty(value = "本位币金额")
    @NotNull(message = "{NotNull.FmsInvoiceApplicationSourceCardDTO.baseCurrencyAmount}")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "本位币别")
    private String baseCurrency;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal sourceSubmitDateRate;

    @ApiModelProperty(value = "本张卡片申请开票本位币金额")
    private BigDecimal applyInvoiceAmount;

    @ApiModelProperty(value = "费用并入产品（0-否 1-是）")
    private Integer feeMergeProduct;

    @ApiModelProperty(value = "分摊规则（1-按数量比例 2-按金额比例")
    private Integer allocationRule;

    @ApiModelProperty(value = "逆向标记（0 正常 1 作废 2关闭）")
    private Integer isCancel = 0;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged = 0;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke = 0;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    // 销售订单产品明细
    @Valid
    @ApiModelProperty(value = "当前卡片产品明细列表")
    private List<FmsInvoiceSourceProductDTO> productItemList;

    // 销售订单费用明细
    @Valid
    @ApiModelProperty(value = "原始订单费用明细")
    private List<FmsInvoiceApplicationSourceFeeDTO> sourceFeeList;

    // 开票明细卡片
    @Valid
    @ApiModelProperty(value = "开票明细卡片", required = true)
    @NotNull(message = "{NotNull.FmsInvoiceApplicationSourceCardDTO.invoiceCardList}")
    @Size(min = 1, message = "{Size.FmsInvoiceApplicationSourceCardDTO.invoiceCardList}")
    private List<FmsInvoiceApplicationInvoiceCardDTO> invoiceCardList;
}
