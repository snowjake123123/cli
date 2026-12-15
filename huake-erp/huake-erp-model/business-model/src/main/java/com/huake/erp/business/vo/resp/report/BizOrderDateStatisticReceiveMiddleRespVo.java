package com.huake.erp.business.vo.resp.report;

import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单收款分析
 *
 * @author heyangyang
 * @since 2024-11-01
 */
@Getter
@Setter
public class BizOrderDateStatisticReceiveMiddleRespVo implements Serializable {

    /**
     * 收款状态: 0 未收款 1 部分收款 2 已收款
     *
     * @see BizOrderCollectionStatusEnum
     */
    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    /**
     * 订单数量
     */
    @ApiModelProperty(value = "订单数量")
    private Integer orderQuantity;

    /**
     * 订单数量占比
     */
    @ApiModelProperty(value = "订单数量占比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal orderQuantityRate;

}
