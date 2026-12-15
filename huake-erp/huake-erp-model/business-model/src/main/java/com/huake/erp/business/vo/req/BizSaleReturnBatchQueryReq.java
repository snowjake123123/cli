package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 销售退货批次候选查询条件：按来源销售订单查询，退货单未保存的创建期与已保存单据的编辑态统一使用。
 *
 * @author 杨海生
 * @since 2026-08-21
 */
@Data
@ToString
@ApiModel(value = "BizSaleReturnBatchQueryReq", description = "销售退货批次候选查询条件")
public class BizSaleReturnBatchQueryReq implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 来源销售订单类型：12 内销订单 13 出口订单。
     */
    @NotNull
    @ApiModelProperty("来源销售订单类型：12 内销订单 13 出口订单")
    private Integer saleType;

    /**
     * 来源销售订单 ID。
     */
    @NotNull
    @ApiModelProperty("来源销售订单ID")
    private Long saleId;

    /**
     * 产品 ID。
     */
    @NotNull
    @ApiModelProperty("产品ID")
    private Long pdId;

    /**
     * SKU 产品 ID。
     */
    @NotNull
    @ApiModelProperty("SKU产品ID")
    private Long skuPdId;

    /**
     * 来源售后服务单 ID；由售后服务单生成退货单时传入，用于排除该售后单自身的补发出库，
     * 直接从销售订单创建时不传。
     */
    @ApiModelProperty("来源售后服务单ID（由售后服务单生成时传入，用于排除该售后单自身补发行）")
    private Long sourceAfterSalesOrderId;
}
