package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 收款单新增/修改数据
 *
 * @author heyangyang
 * @since 2023-06-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("FmsCollectionUpsertVo")
public class FmsCollectionUpsertVo implements Serializable {

    /**
     * 收款单基本信息
     */
    @NotNull(message = "{NotNull.FmsCollectionUpsertVo.claim}")
    @ApiModelProperty("收款单基本信息")
    @Valid
    private Claim claim;

    /**
     * 收款单关联订单信息
     */
    @ApiModelProperty("收款单关联订单信息")
    @NotNull(message = "{NotNull.FmsCollectionUpsertVo.relates}")
    @Size(min = 1, message = "{Size.FmsCollectionUpsertVo.relates}")
    @Valid
    private List<Relate> relates;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    /**
     * 收款单基本信息编辑
     *
     * @author heyangyang
     * @since 2023-06-02
     */
    @Getter
    @Setter
    @ApiModel("收款单基本信息编辑")
    public static class Claim {
        /**
         * 主键
         */
        @NotNull(message = "{NotNull.Claim.orderId}", groups = {UpdateGroup.class})
        @ApiModelProperty(value = "主键")
        private Long orderId;

        /**
         * 单据编号
         */
        @ApiModelProperty("单据编号")
        private String orderCode;
        @ApiModelProperty("审核状态")
        private Integer flowState;
        @ApiModelProperty("流程id")
        private Long instanceId;
        /**
         * 单据日期
         */
        @ApiModelProperty("单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date orderDate;
        /**
         * 到账日期
         */
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        @ApiModelProperty("到账日期")
        private Date receiveDate;
        /**
         * 到账金额
         */
        @ApiModelProperty("到账金额")
        private BigDecimal arrivalAmount;
        /**
         * 到账币别
         */
        @ApiModelProperty("到账币别")
        private Long currencyId;
        /**
         * 到账币别名称
         */
        @ApiModelProperty("到账币别名称")
        private String currencyName;
        /**
         * 到账人民币
         */
        @ApiModelProperty("到账人民币")
        private BigDecimal receivedAmountCNY;
        /**
         * 收款账户id
         */
        @ApiModelProperty("收款账户id")
        private Long receiptAccountId;
        /**
         * 收款账户
         */
        @ApiModelProperty("收款账户")
        private String accountName;
        /**
         * 收款名称
         */
        @ApiModelProperty("收款名称")
        private String receiptName;
        /**
         * 收款账号
         */
        @ApiModelProperty("收款账号")
        private String receiptAccountNo;
        /**
         * 银行名称
         */
        @ApiModelProperty("银行名称")
        private String bankName;

        /**
         * 付款账号id
         */
        @ApiModelProperty("付款账户id")
        private Long paymentAccountId;
        /**
         * 付款名称
         */
        @ApiModelProperty("付款名称")
        private String paymentName;
        /**
         * 付款账号
         */
        @ApiModelProperty("付款账号")
        private String paymentAccount;
        /**
         * 付款银行
         */
        @ApiModelProperty("付款银行")
        private String paymentBank;
        /**
         * 付款国家id
         */
        @ApiModelProperty("付款国家id")
        private Long paymentCountry;
        /**
         * 付款国家名称
         */
        @ApiModelProperty("付款国家名称")
        private String paymentCountryName;
        /**
         * 付款备注
         */
        @ApiModelProperty("付款备注")
        private String paymentRemarks;

        /**
         * 实收金额
         */
        @ApiModelProperty(value = "实收金额")
        private BigDecimal realIncomeAmount;
    }

    /**
     * 收款单关联订单编辑
     *
     * @author heyangyang
     * @since 2023-06-02
     */
    @Getter
    @Setter
    @ApiModel("收款单关联订单信息编辑")
    public static class Relate {

        /**
         * 主键
         */
        @ApiModelProperty(value = "主键")
        @NotNull(message = "{NotNull.Relate.id}", groups = {UpdateGroup.class})
        private Long id;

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
         * 本位币别id
         */
        @ApiModelProperty("本位币别id")
        private Long standardCurrencyId;
        /**
         * 本位币别
         */
        @ApiModelProperty("本位币别名称")
        private String standardCurrencyName;
    }

}
