package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 生产任务单仓库仓位批次查询入参。
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Getter
@Setter
@ApiModel(value = "BizProductionOrderWarehouseReqVo", description = "生产任务单仓库仓位批次查询入参")
public class BizProductionOrderWarehouseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 生产任务单 ID。
     */
    @NotNull(message = "{NotNull.BizProductionOrderWarehouseReqVo.id}")
    @ApiModelProperty(value = "生产任务单ID", required = true)
    private Long id;

    /**
     * 生产任务单物料行 ID。
     */
    @NotNull(message = "{NotNull.BizProductionOrderWarehouseReqVo.materialId}")
    @ApiModelProperty(value = "物料行ID", required = true)
    private Long materialId;
}
