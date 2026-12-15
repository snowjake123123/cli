package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 采购订单执行分析报表数据响应实体类(付款状态)
 *
 * @author lw
 * @version 1.0
 * @since 2025-04-08
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单执行分析报表数据响应实体类(付款状态)")
public class PurchasePayStatusPercentRespRespVo extends PurchaseAmountNumBaseRespVo {

    @Serial
    private static final long serialVersionUID = 2754575215223540L;

    /**
     * 付款状态：1已付款、2部分付款、3未付款、4无需付款。
     */
    @ApiModelProperty("付款状态：1已付款、2部分付款、3未付款、4无需付款")
    private Integer payStatus;
}