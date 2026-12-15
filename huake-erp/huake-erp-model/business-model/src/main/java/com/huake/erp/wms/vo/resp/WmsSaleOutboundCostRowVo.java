package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售订单维度的实际出库净量与已结转库存成本行，供业务对账、销售利润等财务报表统一取数。
 *
 * @author 杨海生
 * @since 2026-08-19
 */
@Getter
@Setter
@ApiModel(value = "WmsSaleOutboundCostRowVo", description = "销售订单实际出库成本行")
public class WmsSaleOutboundCostRowVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "销售订单类型 12-内销订单 13-出口订单")
    private Integer saleOrderType;

    @ApiModelProperty(value = "销售订单 ID")
    private Long saleOrderId;

    @ApiModelProperty(value = "实际出库单据类型，销售出库单为 9")
    private Integer executionBillType;

    @ApiModelProperty(value = "实际出库单据 ID")
    private Long executionBillId;

    @ApiModelProperty(value = "实际出库单据编号")
    private String executionBillCode;

    @ApiModelProperty(value = "实际出库单据制单人 ID")
    private Long executionBillCreatorId;

    @ApiModelProperty(value = "净出库数量，出库数量减冲销出库数量")
    private BigDecimal netOutboundQty;

    @ApiModelProperty(value = "已结转库存成本净额，出库结转金额减冲销结转金额，仅统计当前有效且业务选用的已完成结转")
    private BigDecimal costAmount;

    @ApiModelProperty(value = "待核算净数量，存在实际出库事实但无已完成选用结转的数量，不计入成本金额")
    private BigDecimal unsettledQty;
}
