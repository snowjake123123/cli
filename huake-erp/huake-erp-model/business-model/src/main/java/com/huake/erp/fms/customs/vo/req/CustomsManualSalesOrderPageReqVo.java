package com.huake.erp.fms.customs.vo.req;

import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 手动匹配销售订单选择页查询参数。
 */
@Getter
@Setter
@ApiModel(value = "CustomsManualSalesOrderPageReqVo", description = "手动匹配销售订单分页查询参数")
public class CustomsManualSalesOrderPageReqVo extends PermissionParamVo {

    @ApiModelProperty("页数")
    private Integer pageNum = 1;

    @ApiModelProperty("每页显示条数")
    private Integer pageSize = 20;

    @ApiModelProperty("销售订单号、客户名称或销售制单人关键字")
    private String keyword;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty("电子报关单主表ID")
    @NotNull(message = "{NotNull.CustomsManualSalesOrderPageReqVo.customsId}")
    private Long customsId;
}
