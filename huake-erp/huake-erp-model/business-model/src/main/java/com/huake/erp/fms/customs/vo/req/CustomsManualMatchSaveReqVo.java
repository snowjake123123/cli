package com.huake.erp.fms.customs.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import com.huake.erp.model.base.vo.PermissionParamVo;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 手动匹配销售订单保存参数。
 */
@Getter
@Setter
@ApiModel(value = "CustomsManualMatchSaveReqVo", description = "手动匹配销售订单保存参数")
public class CustomsManualMatchSaveReqVo extends PermissionParamVo {

    @ApiModelProperty("电子报关单主表ID")
    @NotNull(message = "{NotNull.CustomsManualMatchSaveReqVo.customsId}")
    private Long customsId;

    @ApiModelProperty("按 XML 合同协议号提交要修改的销售订单卡片")
    @NotEmpty(message = "{NotEmpty.CustomsManualMatchSaveReqVo.salesOrders}")
    @Size(max = 100, message = "{Size.CustomsManualMatchSaveReqVo.salesOrders}")
    @Valid
    private List<@NotNull SalesOrder> salesOrders;

    @ApiModelProperty("报关单版本号")
    @NotNull(message = "{NotNull.CustomsManualMatchSaveReqVo.version}")
    private Integer version;

    @ApiModelProperty("幂等请求号")
    @NotBlank(message = "{NotBlank.CustomsManualMatchSaveReqVo.requestNo}")
    private String requestNo;

    @Getter
    @Setter
    @ApiModel("CustomsManualMatchSalesOrder")
    public static class SalesOrder {
        @ApiModelProperty("卡片对应的原始 XML 合同协议号")
        @NotBlank
        private String sourceContractNo;

        @ApiModelProperty("人工选择的销售订单ID")
        @NotNull
        private Long saleOrderId;
    }
}
