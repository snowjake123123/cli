package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 委外拣配单仓库仓位批次查询入参。
 *
 * @author 杨海生
 * @since 2026-08-23
 */
@Getter
@Setter
@ApiModel(value = "PmOutsourcingPackingWarehouseReqVo", description = "委外拣配单仓库仓位批次查询入参")
public class PmOutsourcingPackingWarehouseReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 委外拣配单 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingPackingWarehouseReqVo.packingId}")
    @ApiModelProperty(value = "委外拣配单ID", required = true)
    private Long packingId;

    /**
     * 拣配物料行 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingPackingWarehouseReqVo.materialId}")
    @ApiModelProperty(value = "拣配物料行ID", required = true)
    private Long materialId;
}
