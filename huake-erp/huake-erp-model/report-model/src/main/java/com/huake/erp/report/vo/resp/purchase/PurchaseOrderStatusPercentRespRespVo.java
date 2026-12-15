package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 采购订单执行分析报表数据响应实体类(订单状态)
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单执行分析报表数据响应实体类(订单状态)")
public class PurchaseOrderStatusPercentRespRespVo extends PurchaseAmountNumBaseRespVo {

    @Serial
    private static final long serialVersionUID = 2735457215223540L;

    @ApiModelProperty("订单状态")
    private Integer orderStatus;
}