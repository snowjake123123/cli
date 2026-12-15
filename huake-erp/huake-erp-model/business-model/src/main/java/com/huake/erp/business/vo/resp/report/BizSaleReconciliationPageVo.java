package com.huake.erp.business.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 业务对账报表反参
 *
 * @author xiaokang
 * @since 2025-03-13
 */

@Getter
@Setter
@ToString
@ApiModel(value = "BizSaleReconciliationPageVo", description = "业务对账报表")
public class BizSaleReconciliationPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 439084597259530949L;

    private Integer rowIndex;

    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "订单创建时间")
    private Date createTime;

    @ApiModelProperty(value = "销售单id")
    private Long saleOrderId;

    @ApiModelProperty(value = "销售单号")
    private String saleOrderCode;

    @ApiModelProperty(value = "单据状态 -2 关闭中 -1 作废中 2 执行中 3 已完成 4 已关闭")
    private Integer saleOrderStatus;

    @ApiModelProperty(value = "销售单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date saleOrderDate;

    @ApiModelProperty(value = "销售订单类型 12-内销 13-出口")
    private Integer orderType;

    @ApiModelProperty(value = "销售类型：1 样品单 2 新签订单 3 复购订单 4 赠品单")
    private Integer saleType;

    @ApiModelProperty(value = "币别Id")
    private Long currencyId;

    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "本位币订单合计金额")
    private BigDecimal baseCurrencyTotalAmount;

    @ApiModelProperty(value = "订单制单人id")
    private Long createBy;

    @ApiModelProperty(value = "订单制单人名称")
    private String createName;

    @ApiModelProperty(value = "销售部门id")
    private Long deptId;

    @ApiModelProperty(value = "销售部门名称")
    private String deptName;

    @ApiModelProperty(value = "是否含税 0 否 1 是")
    private Boolean tax;

    @ApiModelProperty(value = "是否报关 0 否 1 是 2空")
    private Integer declareCustoms;

    @ApiModelProperty("结汇总额(元)")
    private BigDecimal totalExchangeSettlementAmount;

    @ApiModelProperty("供货总额(元)")
    private BigDecimal totalSupplyOrderAmount;

    @ApiModelProperty("费用总额(元)")
    private BigDecimal totalExpenseOrderAmount;

    /**
     * 毛利润=结汇总额-供货总额-费用总额，指标问号说明(前端)，毛利率等于毛利润除以结汇总额(本币)*100%，保留2位小数
     */
    @ApiModelProperty(value = "毛利润(元)")
    private BigDecimal grossProfit = BigDecimal.ZERO;

    @ApiModelProperty(value = "毛利率")
    private String grossProfitRate = "0.00";

    @ApiModelProperty(value = "数据更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty(value = "收款信息列表")
    private List<CollectionClaimVo> collectionClaimList = new ArrayList<>();

    @ApiModelProperty(value = "供货信息列表")
    private List<SupplyOrderVo> supplyOrderList = new ArrayList<>();

    @ApiModelProperty(value = "费用信息列表")
    private List<FmsExpenseVo> fmsExpenseList = new ArrayList<>();


    @Getter
    @Setter
    @ToString
    @ApiModel("业务对账报表-收款信息")
    public static class CollectionClaimVo {

        @ApiModelProperty("收款认领单id")
        private Long orderId;

        @ApiModelProperty("收款认领单编号")
        private String orderCode;

        @ApiModelProperty("到账日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date receiveDate;

        @ApiModelProperty("到账类型 1-全款 2-非全款")
        private Integer isFullReceipt;

        @ApiModelProperty("收款账户id")
        private Long receiptAccountId;

        @ApiModelProperty("收款账户")
        private String receiptAccountName;

        @ApiModelProperty("结汇金额(元)")
        private BigDecimal exchangeSettlementAmount = BigDecimal.ZERO;

        @ApiModelProperty("认领人id")
        private Long claimantId;

        @ApiModelProperty("认领人姓名")
        private String claimantName;

    }

    @Getter
    @Setter
    @ToString
    @ApiModel("业务对账报表-供货信息")
    public static class SupplyOrderVo {

        @ApiModelProperty("供货单id")
        private Long supplyOrderId;

        @ApiModelProperty("供货单号")
        private String supplyOrderCode;

        @ApiModelProperty("供货类型 3-采购 7-生产 9-销售出库单（库存供货）；11/14/21 为历史入库单口径")
        private Integer supplyOrderType;

        /**
         * 供货本位币成本，缺失时保留空值，由报表拒绝计算利润。
         */
        @ApiModelProperty("供货金额（本位币）")
        private BigDecimal supplyOrderAmount;

    }

    @Getter
    @Setter
    @ToString
    @ApiModel("业务对账报表-费用信息")
    public static class FmsExpenseVo {

        @ApiModelProperty("费用单id")
        private Long expenseOrderId;

        @ApiModelProperty("费用单号")
        private String expenseOrderCode;

        @ApiModelProperty("费用单据类型 26-付款申请单 44-费用报销单")
        private Integer expenseOrderType;

        @ApiModelProperty("费用金额(元)")
        private BigDecimal expenseOrderAmount = BigDecimal.ZERO;

    }

}
