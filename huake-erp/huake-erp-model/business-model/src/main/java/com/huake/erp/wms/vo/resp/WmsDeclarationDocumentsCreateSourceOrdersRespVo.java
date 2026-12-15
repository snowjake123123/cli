package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-12-10
 */
@Getter
@Setter
@ApiModel("报关单证新增 源单下拉列表")
public class WmsDeclarationDocumentsCreateSourceOrdersRespVo implements Serializable {

    @ApiModelProperty("源单id")
    private Long billId;

    @ApiModelProperty("是否合并")
    private Boolean isMerge;

    @ApiModelProperty("源单编号")
    private String billCode;

    @ApiModelProperty("源单类型")
    private Integer billType;

    @ApiModelProperty("选中的源单id")
    private Long selectedSaleOrderId;

    @ApiModelProperty("选中的源单编号")
    private Integer selectedSaleOrderType;

    @ApiModelProperty("销售跟单员id")
    private Long saleFollowerId;

    @ApiModelProperty("销售跟单员")
    private String saleFollowerName;

    @ApiModelProperty
    private List<RelationSaleOrders> relationSaleOrders;

    @Getter
    @Setter
    public static class RelationSaleOrders implements Serializable {

        @ApiModelProperty("销售订单id")
        private Long saleOrderId;

        @ApiModelProperty("销售订单编码")
        private String saleOrderCode;

        @ApiModelProperty("销售订单类型")
        private String saleOrderType;
    }
}
