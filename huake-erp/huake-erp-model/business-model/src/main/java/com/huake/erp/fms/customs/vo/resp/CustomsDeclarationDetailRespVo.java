package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 电子报关单详情响应。
 */
@Getter
@Setter
@ApiModel(value = "CustomsDeclarationDetailRespVo", description = "电子报关单详情响应")
public class CustomsDeclarationDetailRespVo {
    @ApiModelProperty("电子报关单主表详情")
    private CustomsDeclarationRespVo declaration;

    @ApiModelProperty("报关商品明细列表")
    private List<CustomsItemRespVo> items;

    @ApiModelProperty("按销售订单、采购订单嵌套分组的配单明细")
    private List<CustomsSalesOrderGroupRespVo> allocationGroups;
}
