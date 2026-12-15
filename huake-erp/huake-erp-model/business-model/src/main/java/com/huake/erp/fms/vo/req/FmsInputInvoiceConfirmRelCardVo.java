package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.vo.resp.FmsInputInvoiceCostVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceInvoiceCardVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceProductVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 进项发票确认核销-开票内容卡片
 * （对应销项 FmsOutputInvoiceConfirmRelCardVo）
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票确认核销-开票内容卡片")
public class FmsInputInvoiceConfirmRelCardVo implements Serializable {

    @ApiModelProperty("源单卡片id")
    private Long id;

    @ApiModelProperty("进项发票主表ID")
    private Long inputInvoiceId;

    @ApiModelProperty("源单Id（关联订单id）")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderNo;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("关联订单版本")
    private Integer sourceOrderVersion;

    @ApiModelProperty("进项发票版本（乐观锁）")
    private Integer version;

    @ApiModelProperty(value = "关联提交时汇率")
    private BigDecimal submitRate;

    @ApiModelProperty("订单金额")
    private BigDecimal relOrderAmount;

    @ApiModelProperty("订单币别")
    private String relOrderCurrency;

    @ApiModelProperty("订单本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("本位币别")
    private String baseCurrency;

    @ApiModelProperty("未收票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty("本次收票金额")
    private BigDecimal invoicedAmount;

    @ApiModelProperty("费用并入产品（0‑否 1‑是）")
    private Integer feeMergeProduct;

    @ApiModelProperty("分摊规则（1‑按数量比例 2‑按金额比例）")
    private Integer allocationRule;

    @ApiModelProperty("逆向标记（0 正常 1 作废 2关闭）")
    private Integer isCancel;

    @ApiModelProperty("源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty("源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty("是否冻结 0否 1是")
    private Integer isFreeze;

    @ApiModelProperty("冻结次数")
    private Integer freezeFrequency;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty(value = "产品信息列表")
    private List<FmsInputInvoiceProductVo> productItemList = new ArrayList<>();

    @ApiModelProperty(value = "费用信息列表")
    private List<FmsInputInvoiceCostVo> sourceFeeList = new ArrayList<>();

    @ApiModelProperty(value = "开票明细卡片列表，一个卡片下包含多条开票明细细节")
    private List<FmsInputInvoiceInvoiceCardVo> invoiceCardList = new ArrayList<>();
}
