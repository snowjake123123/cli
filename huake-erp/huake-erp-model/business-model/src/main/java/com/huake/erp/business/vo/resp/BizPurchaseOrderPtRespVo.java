package com.huake.erp.business.vo.resp;

import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 采购订单打印模板数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-08
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单打印模板数据响应实体类")
public class BizPurchaseOrderPtRespVo extends PrintModel {
    @Serial
    private static final long serialVersionUID = -6777946773569388223L;

    @ApiModelProperty("基本信息")
    private BizPurchaseOrderBasePrintRespVo orderBase;

    @ApiModelProperty("产品信息")
    private List<BizPurchaseOrderProductPrintRespVo> orderProducts;

    @ApiModelProperty("供货商详细信息")
    private BpSupplierArchivesDetails supplierDetails;

    @ApiModelProperty("财务信息")
    private BizPurchaseOrderFinancePtVo orderFinance;

    @ApiModelProperty("物流信息")
    private BizPurchaseOrderLogistics orderLogistics;

    @ApiModelProperty("交易信息")
    private BizPurchaseOrderTrade orderTrades;

    @ApiModelProperty("费用信息")
    private List<BizCost> bizCosts;

}
