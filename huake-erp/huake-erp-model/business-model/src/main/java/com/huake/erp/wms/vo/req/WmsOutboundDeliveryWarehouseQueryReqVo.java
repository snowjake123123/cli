package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 出库单产品仓库仓位批次查询入参。
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Getter
@Setter
@ApiModel(value = "WmsOutboundDeliveryWarehouseQueryReqVo", description = "出库单产品仓库仓位批次查询入参")
public class WmsOutboundDeliveryWarehouseQueryReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 出库单 ID。
     */
    @NotNull(message = "{NotNull.WmsOutboundDeliveryWarehouseQueryReqVo.billId}")
    @ApiModelProperty(value = "出库单ID", required = true)
    private Long billId;

    /**
     * 出库单产品主键 ID。
     */
    @NotNull(message = "{NotNull.WmsOutboundDeliveryWarehouseQueryReqVo.packingProductId}")
    @ApiModelProperty(value = "产品主键ID", required = true)
    private Long packingProductId;
}
