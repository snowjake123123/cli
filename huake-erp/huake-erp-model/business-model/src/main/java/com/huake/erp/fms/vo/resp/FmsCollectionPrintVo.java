package com.huake.erp.fms.vo.resp;

import com.alibaba.fastjson2.annotation.JSONField;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 收款单
 *
 * @author kimi
 * @since 2024-06-12
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "FmsCollectionPrintVo", description = "FmsCollectionPrintVo")
public class FmsCollectionPrintVo extends PrintModel {
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty("基本信息")
    private PrintBaseInfo base;

    @ApiModelProperty("关联订单")
    private List<PrintSourceOrderInfo> orderInfos;

    @Getter
    @Setter
    public static class PrintBaseInfo {
        /**
         * 收款账户
         */
        @ApiModelProperty("收款账户")
        private String accountName;

        @ApiModelProperty("单据编号")
        private String orderCode;
        /**
         * 银行名称
         */
        @ApiModelProperty("银行名称")
        private String bankName;
        @ApiModelProperty("单据编号-创建时间")
        @JSONField(format = "yyyy-MM-dd")
        private Date orderDate;
    }

    @Getter
    @Setter
    public static class PrintSourceOrderInfo {

        @ApiModelProperty("关联订单类型 12内销13出口135跨境订单136在线订单")
        private String sourceOrderTypeName;

        @ApiModelProperty("关联订单编号")
        private String sourceOrderCode;
        /**
         * 源制单人名称
         */
        @ApiModelProperty("源制单人名称")
        private String sourceOrderCreateName;
        /**
         * 订单金额
         */
        @ApiModelProperty("订单金额")
        private BigDecimal orderAmount;
        /**
         * 币别名称
         */
        @ApiModelProperty("币别名称")
        private String currencyName;
        /**
         * 手续费
         */
        @ApiModelProperty("手续费")
        private BigDecimal troubleCharge;
        /**
         * 实收金额
         */
        @ApiModelProperty("实收金额")
        private BigDecimal realIncomeAmount;
        /**
         * 本位币别
         */
        @ApiModelProperty("本位币别名称")
        private String standardCurrencyName;
    }
}
