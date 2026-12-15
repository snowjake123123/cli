package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 委外订单仓库仓位批次查询入参。
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Getter
@Setter
@ApiModel(value = "PmOutsourcingOrderWarehouseReqVo", description = "委外订单仓库仓位批次查询入参")
public class PmOutsourcingOrderWarehouseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 委外订单 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingOrderWarehouseReqVo.orderId}")
    @ApiModelProperty(value = "委外订单ID", required = true)
    private Long orderId;

    /**
     * 委外订单物料行 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingOrderWarehouseReqVo.materialId}")
    @ApiModelProperty(value = "物料行ID", required = true)
    private Long materialId;
}
