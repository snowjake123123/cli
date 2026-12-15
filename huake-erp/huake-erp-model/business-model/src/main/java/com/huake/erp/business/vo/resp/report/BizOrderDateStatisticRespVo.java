package com.huake.erp.business.vo.resp.report;

import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 内销/出口订单 统一数据调整
 *
 * @author heyangyang
 * @since 2024-11-01
 */
@Getter
@Setter
public class BizOrderDateStatisticRespVo extends BizBatchCurrencySubmitVo implements Serializable {

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期 格式yyyy-MM-dd")
    private Date documentDate;

    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    /**
     * 本位币
     */
    @ApiModelProperty(value = "本位币")
    private BigDecimal baseCurrencyOrderAmount;

    /**
     * 单据状态: 1 未完成 2 执行中 3 已完成 4 已作废
     */
    @ApiModelProperty(value = "单据状态: 1 未完成 2 执行中 3 已完成 4 已作废 5 关闭状态")
    private Integer documentStatus;

    /**
     * 收款状态: 0 未收款 1 部分收款 2 已收款
     *
     * @see BizOrderCollectionStatusEnum
     */
    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    /**
     * 收款金额
     */
    @ApiModelProperty(value = "收款金额")
    private BigDecimal receiptAmount;

    /**
     * 本位币
     */
    @ApiModelProperty(value = "本位币")
    private BigDecimal baseCurrencyReceiptAmount;


}
