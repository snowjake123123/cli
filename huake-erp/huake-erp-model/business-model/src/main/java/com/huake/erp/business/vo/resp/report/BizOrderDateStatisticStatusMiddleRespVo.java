package com.huake.erp.business.vo.resp.report;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 内销/出口订单 统一数据调整
 *
 * @author heyangyang
 * @since 2024-11-01
 */
@Getter
@Setter
public class BizOrderDateStatisticStatusMiddleRespVo implements Serializable {

    /**
     * 单据状态: 1 未完成 2 执行中 3 已完成 4 已作废
     */
    @ApiModelProperty(value = "单据状态: 1 未完成 2 执行中 3 已完成 4 已作废 5 关闭状态")
    private Integer documentStatus;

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
