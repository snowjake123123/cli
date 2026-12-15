package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 生产领料单仓库仓位批次查询入参。
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Getter
@Setter
@ApiModel(value = "PmProductionRequisitionWarehouseReqVo", description = "生产领料单仓库仓位批次查询入参")
public class PmProductionRequisitionWarehouseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 生产领料单 ID。
     */
    @NotNull(message = "{NotNull.PmProductionRequisitionWarehouseReqVo.requisitionId}")
    @ApiModelProperty(value = "领料单ID", required = true)
    private Long requisitionId;

    /**
     * 生产领料单物料行 ID。
     */
    @NotNull(message = "{NotNull.PmProductionRequisitionWarehouseReqVo.materialId}")
    @ApiModelProperty(value = "物料行ID", required = true)
    private Long materialId;
}
