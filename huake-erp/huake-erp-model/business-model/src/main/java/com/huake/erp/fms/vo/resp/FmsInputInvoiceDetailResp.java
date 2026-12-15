package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsInputInvoiceOld;
import com.huake.erp.fms.entity.FmsInputInvoiceRelationOrder;
import com.huake.erp.fms.entity.FmsOutputInvoiceInfo;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderCost;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 进项发票详情反参
 *
 * @author jiangzc
 * @since 2023-07-01
 */
@Setter
@Getter
@ToString
@ApiModel("进项发票详情反参")
public class FmsInputInvoiceDetailResp {

    @ApiModelProperty("基础信息")
    private FmsInputInvoiceOld invoice;

    @ApiModelProperty("订单信息")
    private List<FmsInputInvoiceRelationOrder> orders;

    @ApiModelProperty("产品信息")
    private List<FmsOutputInvoiceRelationOrderProduct> products;

    @ApiModelProperty("费用信息")
    private List<FmsOutputInvoiceRelationOrderCost> costs;

    @ApiModelProperty("发票信息")
    private List<FmsOutputInvoiceInfo> invoiceInfos;
}
