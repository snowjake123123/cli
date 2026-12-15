package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizPurchaseOrderBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel(description = "采购订单数据包含销售跟单员", value = "BizPurchaseOrderSaleFollowerRespVo")
public class BizPurchaseOrderSaleFollowerRespVo extends BizPurchaseOrderBase {
    @ApiModelProperty("销售跟单员")
    private Long saleFollowerId;

    @ApiModelProperty("销售跟单员名称")
    private String saleFollowerName;
}
