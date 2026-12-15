package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 手动匹配销售订单选择项。
 */
@Getter
@Setter
@ApiModel(value = "CustomsManualSalesOrderRespVo", description = "手动匹配销售订单选择项")
public class CustomsManualSalesOrderRespVo {

    @ApiModelProperty("销售订单ID")
    private Long id;

    @ApiModelProperty("销售订单号")
    private String no;

    @ApiModelProperty("来源合同协议号/出口订单编号")
    private String sourceContractNo;

    @ApiModelProperty("客户ID")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("销售制单人ID")
    private Long salesPreparedBy;

    @ApiModelProperty("销售制单人名称")
    private String salesPreparedName;

    @ApiModelProperty("单据状态")
    private Integer documentStatus;

    @ApiModelProperty("是否已被当前报关单人工选择")
    private Boolean selected;
}
