package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 手动匹配销售订单保存结果。
 */
@Getter
@Setter
@ApiModel(value = "CustomsManualMatchRespVo", description = "手动匹配销售订单保存结果")
public class CustomsManualMatchRespVo {

    @ApiModelProperty("电子报关单主表ID")
    private Long declarationId;

    @ApiModelProperty("当前匹配状态：0未匹配、1部分匹配、2全部匹配")
    private Integer matchStatus;

    @ApiModelProperty("已绑定销售订单数量")
    private Integer salesOrderCount;

    @ApiModelProperty("当前关联单据列表")
    private List<CustomsRelatedDocumentRespVo> relatedDocuments;

    @ApiModelProperty("按销售订单、采购订单分组的候选关系")
    private List<CustomsSalesOrderGroupRespVo> allocationGroups;
}
