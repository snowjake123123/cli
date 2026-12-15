package com.huake.erp.business.vo.resp.trace;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 销售订单跟踪阶段状态 VO
 *
 * @author xiaokang
 * @since 2025-03-05
 */
@Getter
@Setter
@ToString
@ApiModel("销售订单跟踪阶段状态 VO")
public class BizSalesOrderTraceStageVo {

    @ApiModelProperty("订单阶段状态")
    private Integer orderStageStatus;

    /**
     * 销售订单当前业务状态。
     */
    @ApiModelProperty("销售订单当前业务状态")
    private Integer orderStatus;

    @ApiModelProperty("是否显示备货状态")
    private Boolean showWarehousingStatus = true;

    @ApiModelProperty("备货状态 0-待备货 1-部分备货 2-备货完成")
    private Integer warehousingStatus;

    @ApiModelProperty("发货状态 0-待发货 1-部分发货 2-发货完成")
    private Integer shipmentStatus;

    @ApiModelProperty(value = "制单状态 1-未完成 3-已完成")
    private Integer declarationDocumentStatus;

    @ApiModelProperty(value = "收款状态 0-待收款 1-部分收款 2-收款完成")
    private Integer receiptStatus;

    @ApiModelProperty("开票状态 0-待开票 1-部分开票 2-开票完成")
    private Integer invoicedStatus;

    @ApiModelProperty("售后状态 1-无售后 2-售后中 3-售后完成")
    private Integer afterSalesStatus;
}
