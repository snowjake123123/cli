package com.huake.erp.business.vo.resp.trace;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 采购订单追踪各阶段信息
 *
 * @author xiaokang
 * @since 2025-01-20
 */
@Getter
@Setter
@ToString
public class BizPurchaseTraceStageVo {

    @ApiModelProperty("订单阶段状态")
    private Integer orderStageStatus;

    /**
     * 采购订单当前业务状态。
     */
    @ApiModelProperty("采购订单当前业务状态")
    private Integer orderStatus;

    @ApiModelProperty("入库状态 0-未入库 1-部分入库 2-已入库")
    private Integer entryStatus;

    @ApiModelProperty("发票状态 1-未收票 2-部分收票 3-已收票")
    private Integer invoiceStatus;

    @ApiModelProperty("付款状态 1-已付款 2-部分付款 3-未付款")
    private Integer paymentStatus;

    @ApiModelProperty("退货状态 1-未退货 2-部分退货 3-全部退货")
    private Integer returnStatus = 1;
}
