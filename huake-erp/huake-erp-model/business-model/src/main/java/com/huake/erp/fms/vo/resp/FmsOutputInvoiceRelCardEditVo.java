package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-11
 */
@Data
@ApiModel(value = "FmsOutputInvoiceRelCardVo", description = "销项发票-开票内容")
public class FmsOutputInvoiceRelCardEditVo implements Serializable {

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "销项发票主表ID")
    private Long outputInvoiceId;

    @ApiModelProperty(value = "是否加急：0普通 1加急")
    private Integer isUrgent;

    @ApiModelProperty(value = "异常标识（0 正常 1 异常）")
    private Integer isAbnormal;

    @ApiModelProperty(value = "源单Id（销售订单主键id）")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单编号（销售订单编号）")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单类型（出口订单/内销订单）")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "销售订单版本")
    private Integer sourceOrderVersion;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal saleSubmitDateRate;

    @ApiModelProperty("销售订单制单人id")
    private Long saleOrderCreateBy;

    @ApiModelProperty("销售订单制单人")
    private String saleOrderCreateName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "订单币别")
    private String orderCurrency;

    @ApiModelProperty(value = "销项发票版本")
    private Integer version;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty(value = "未开票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty(value = "已开票金额")
    private BigDecimal invoicedAmount;

    @ApiModelProperty(value = "费用并入产品（0‑否 1‑是）")
    private Integer feeMergeProduct;

    @ApiModelProperty(value = "分摊规则（1‑按数量比例 2‑按金额比例）")
    private Integer allocationRule;

    @ApiModelProperty(value = "逆向标记（0 正常 1 作废 2关闭）")
    private Integer isCancel;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty(value = "是否冻结 0否 1是；冻结后该卡片不允许继续开票操作")
    private Integer isFreeze;

    @ApiModelProperty(value = "冻结次数")
    private Integer freezeFrequency;

    @ApiModelProperty(value = "排序")
    @TableField("sort")
    private Integer sort;

    @ApiModelProperty(value = "产品信息列表")
    private List<FmsOutputInvoiceProductVo> productList = new ArrayList<>();

    @ApiModelProperty(value = "费用信息列表")
    private List<FmsOutputInvoiceCostVo> costList = new ArrayList<>();

    @ApiModelProperty(value = "开票明细卡片列表，一个卡片下包含多条开票明细细节")
    private List<FmsOutputInvoiceInvoiceCardVo> invoiceCardList = new ArrayList<>();

    @ApiModelProperty("收款记录列表")
    private List<FmsOutputInvoiceReceiveRecordVo> receiveRecordList;
}
