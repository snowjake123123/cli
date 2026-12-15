package com.huake.erp.workbenches.vo;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 我的待办事项
 *
 * @author xiaokang
 * @since 2023-06-27
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MyToDoVo", description = "我的待办事项 VO")
public class MyToDoVo2 {
    @ApiModelProperty("待办-待处理")
    private MyPendingVo pendingVo;

    @ApiModelProperty("待办-销售")
    private MySaleVo saleVo;

    @ApiModelProperty("待办-供应")
    private MySupplyVo supplyVo;

    @ApiModelProperty("待办-质检")
    private MyQualityVo qualityVo;

    @ApiModelProperty("待办-物流")
    private MyLogisticsVo logisticsVo;

    @ApiModelProperty("待办-库存")
    private MyStorageVo storageVo;

    @ApiModelProperty("待办-财务")
    private MyFinanceVo financeVo;

    @ApiModelProperty("待办-人力资源")
    private HrTodoVo hrTodoVo;

    @Getter
    @Setter
    public static class MyPendingVo {
        /**
         * 待处理邮件
         */
        @ApiModelProperty("待处理邮件")
        private Integer mail = NumberConstants.INTEGER_ZERO;
        /**
         * 待处理询价
         */
        @ApiModelProperty("待处理询价")
        private Integer followInquiry = NumberConstants.INTEGER_ZERO;
        /**
         * 待处理任务
         */
        @ApiModelProperty("待处理任务")
        private Integer task = NumberConstants.INTEGER_ZERO;
        /**
         * 待处理计划
         */
        @ApiModelProperty("待处理计划")
        private Integer plan = NumberConstants.INTEGER_ZERO;
        /**
         * 待处理售后
         */
        @ApiModelProperty("待处理售后")
        private Integer afterSale = NumberConstants.INTEGER_ZERO;
        /**
         * 待审核单据
         */
        @ApiModelProperty("待审核单据")
        private Integer approval = NumberConstants.INTEGER_ZERO;
        /**
         * 待参加会议
         */
        @ApiModelProperty("待参加会议")
        private Integer meeting = NumberConstants.INTEGER_ZERO;
    }

    @Getter
    @Setter
    public static class MySaleVo {
        /**
         * 待跟进客户
         */
        @ApiModelProperty("待跟进客户")
        private Integer followCustomer = NumberConstants.INTEGER_ZERO;
        /**
         * 待询价客户
         */
        @ApiModelProperty("待询价客户")
        private Integer inquiryCustomer = NumberConstants.INTEGER_ZERO;
        /**
         * 待询价订单
         */
        @ApiModelProperty("待询价订单")
        private Integer inqSaleInquiryNum = NumberConstants.INTEGER_ZERO;
        /**
         * 待报价客户
         */
        @ApiModelProperty("待报价客户")
        private Integer quoteCustomer = NumberConstants.INTEGER_ZERO;
    }

    @Getter
    @Setter
    public static class MySupplyVo {
        @ApiModelProperty("待供货订单")
        private Integer supplyNum = NumberConstants.INTEGER_ZERO;

        @ApiModelProperty("待采购订单")
        private Integer purchaseNum = NumberConstants.INTEGER_ZERO;

        @ApiModelProperty("待生产订单")
        private Integer productionNum = NumberConstants.INTEGER_ZERO;

        @ApiModelProperty("待报价订单")
        private Integer purInquiryNum = NumberConstants.INTEGER_ZERO;
    }

    @Getter
    @Setter
    public static class MyQualityVo {
        /**
         * 待入库质检
         */
        @ApiModelProperty("待入库质检")
        private Integer inQualityNum = NumberConstants.INTEGER_ZERO;
        /**
         * 待出库质检
         */
        @ApiModelProperty("待出库质检")
        private Integer outQualityNum = NumberConstants.INTEGER_ZERO;
    }

    @Getter
    @Setter
    public static class MyLogisticsVo {
        /**
         * 待发货单据
         */
        @ApiModelProperty("待发货单据")
        private Integer invoiceNum = NumberConstants.INTEGER_ZERO;
        /**
         * 待制单
         */
        @ApiModelProperty("待制单")
        private Integer prepare = NumberConstants.INTEGER_ZERO;
        /**
         * 待结算
         */
        @ApiModelProperty("待结算")
        private Integer settlementNum = NumberConstants.INTEGER_ZERO;
    }

    @Getter
    @Setter
    public static class MyStorageVo {
        /**
         * 待入库
         */

        @ApiModelProperty("待入库")
        private Integer waitEntryNum = NumberConstants.INTEGER_ZERO;
        /**
         * 待出库
         */
        @ApiModelProperty("待出库")
        private Integer waitOutboundNum = NumberConstants.INTEGER_ZERO;
        /**
         * 待拣配
         */
        @ApiModelProperty("待拣配")
        private Integer packingNum = NumberConstants.INTEGER_ZERO;
    }

    @Getter
    @Setter
    public static class MyFinanceVo {
        private Long userId;
        /**
         * 待收款
         */

        @ApiModelProperty("待收款")
        private Integer collectionNum = NumberConstants.INTEGER_ZERO;
        /**
         * 待开票
         */
        @ApiModelProperty("待开票")
        private Integer outputInvoiceNum = NumberConstants.INTEGER_ZERO;
        /**
         * 待付款
         */
        @ApiModelProperty("待付款")
        private Integer paymentNum = NumberConstants.INTEGER_ZERO;
        /**
         * 待收票
         */
        @ApiModelProperty("待收票")
        private Integer inputInvoiceNum = NumberConstants.INTEGER_ZERO;
    }

    @Getter
    @Setter
    public static class HrTodoVo {

        @ApiModelProperty("带评分绩效")
        private Integer evaluationNum = NumberConstants.INTEGER_ZERO;

        @ApiModelProperty("待复审绩效")
        private Integer reviewNum = NumberConstants.INTEGER_ZERO;

        @ApiModelProperty("待面试招聘")
        private Integer interviewNum = NumberConstants.INTEGER_ZERO;
    }
}

