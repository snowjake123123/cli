package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 委外出库单仓库仓位批次查询入参。
 *
 * @author 杨海生
 * @since 2026-08-23
 */
@Getter
@Setter
@ApiModel(value = "PmOutsourcingOutboundWarehouseReqVo", description = "委外出库单仓库仓位批次查询入参")
public class PmOutsourcingOutboundWarehouseReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 委外出库单 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingOutboundWarehouseReqVo.outboundId}")
    @ApiModelProperty(value = "委外出库单ID", required = true)
    private Long outboundId;

    /**
     * 出库物料行 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingOutboundWarehouseReqVo.materialId}")
    @ApiModelProperty(value = "出库物料行ID", required = true)
    private Long materialId;
}
