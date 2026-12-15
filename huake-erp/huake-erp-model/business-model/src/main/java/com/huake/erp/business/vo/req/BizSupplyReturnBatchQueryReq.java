package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 供应退货批次候选查询条件。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Data
@ToString
@ApiModel(value = "BizSupplyReturnBatchQueryReq", description = "供应退货批次候选查询条件")
public class BizSupplyReturnBatchQueryReq implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "退货单ID；编辑未完成单时传入用于回填已录入数量")
    private Long billId;

    @ApiModelProperty(value = "来源订单ID")
    @NotNull
    private Long sourceOrderId;

    @ApiModelProperty(value = "SKU产品ID")
    @NotNull
    private Long skuPdId;

    @ApiModelProperty(value = "仓库类型 1-标品 2-赠品 3-次品；为空查询全部品级")
    private Integer warehouseType;
}
