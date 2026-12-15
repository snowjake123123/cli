package com.huake.erp.business.vo.resp;

import com.huake.erp.pm.vo.resp.PmOutsourcingOrderBaseRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 静默生成下游单据返回结果。
 *
 * @author heyangyang
 * @since 2026-08-23
 */
@Getter
@Setter
@ApiModel("静默生成下游单据返回结果")
public class GeneratedDownstreamOrderRespVo implements Serializable {

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("单据 ID")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("采购订单详情")
    private BizPurchaseOrderRespVo purchaseOrder;

    @ApiModelProperty("生产订单详情")
    private BizProductionOrderDetailRespVo productionOrder;

    @ApiModelProperty("委外订单详情")
    private PmOutsourcingOrderBaseRespVo outsourcingOrder;
}
