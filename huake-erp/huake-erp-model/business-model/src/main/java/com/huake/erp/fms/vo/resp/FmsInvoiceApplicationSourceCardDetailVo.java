package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-05
 */
@Getter
@Setter
@ApiModel("开票申请主表-详情VO")
public class FmsInvoiceApplicationSourceCardDetailVo implements Serializable {

    @ApiModelProperty(value = "主键id")
    private Long id;

    // 卡片顶部源单基础信息
    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单据编号（出口/内销订单号）")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单类型：12内销订单 13出口订单")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "销售订单版本")
    private Integer sourceOrderVersion;

    @ApiModelProperty(value = "制单人")
    private Long sourceCreatorId;

    @ApiModelProperty(value = "制单人")
    private String sourceCreatorName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "订单币别")
    private String orderCurrency;

    @ApiModelProperty(value = "本位币金额")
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
    @TableField("is_cancel")
    private Integer isCancel;

    @ApiModelProperty(value = "源单是否发生版本变更 0否 1是")
    private Integer isSourceChanged;

    @ApiModelProperty(value = "源单是否发生撤回 0否 1是")
    private Integer isSourceRevoke;

    @ApiModelProperty(value = "是否冻结 0否 1是；冻结后该卡片不允许继续开票操作")
    @TableField("is_freeze")
    private Integer isFreeze;

    @ApiModelProperty(value = "排序")
    private Integer sort;


    /**
     * 源单卡片下【产品列表】，对应UI左侧产品信息表格
     */
    @ApiModelProperty(value = "产品列表")
    private List<FmsInvoiceApplicationSourceProductDetailVo> productItemList = new ArrayList<>();

    /**
     * 源单卡片下【费用列表】，对应UI左侧费用信息表格
     */
    @ApiModelProperty(value = "费用列表")
    private List<FmsInvoiceApplicationSourceExpenseDetailVo> sourceFeeList = new ArrayList<>();

    /**
     * 右侧开票行列表
     */
    @ApiModelProperty(value = "开票行列表")
    private List<FmsInvoiceApplicationInvoiceCardDetailVo> invoiceCardList = new ArrayList<>();

}
