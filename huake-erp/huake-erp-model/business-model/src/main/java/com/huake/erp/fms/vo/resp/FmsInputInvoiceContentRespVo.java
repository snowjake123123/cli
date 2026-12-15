package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderCost;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 进项发票发票内容反餐
 *
 * @author jiangzc
 * @since 2023-07-01
 */
@Setter
@Getter
@ToString
@ApiModel("进项发票发票内容反餐")
public class FmsInputInvoiceContentRespVo {

    @ApiModelProperty("产品信息")
    List<FmsOutputInvoiceRelationOrderProduct> products;

    @ApiModelProperty("费用信息")
    List<FmsOutputInvoiceRelationOrderCost> costs;
}
