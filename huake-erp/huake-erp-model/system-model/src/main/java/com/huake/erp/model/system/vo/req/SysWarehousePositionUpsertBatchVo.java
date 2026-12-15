package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 批量新增仓位信息
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Getter
@Setter
@ApiModel(value = "SysWarehousePositionUpsertBatchVo", description = "SysWarehousePositionUpsertBatchVo对象")
public class SysWarehousePositionUpsertBatchVo implements Serializable {

    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    @NotNull(message = "{NotNull.SysWarehousePositionUpsertBatchVo.warehouseId}")
    private Long warehouseId;

    /**
     * 仓库区域id
     */
    @ApiModelProperty("仓库区域id")
    @NotNull(message = "{NotNull.SysWarehousePositionUpsertBatchVo.warehouseAreaId}")
    private Long warehouseAreaId;

    /**
     * 仓库货架id
     */
    @ApiModelProperty("仓库货架id")
    @NotNull(message = "{NotNull.SysWarehousePositionUpsertBatchVo.warehouseShelfId}")
    private Long warehouseShelfId;

    /**
     * 货架层数
     */
    @ApiModelProperty(value = "货架层数")
    @NotNull(message = "{NotNull.SysWarehousePositionUpsertBatchVo.layer}")
    @Range(min = 1, max = 9, message = "{Range.SysWarehousePositionUpsertBatchVo.layer}")
    private Integer layer;

    /**
     * 货架个数
     */
    @ApiModelProperty(value = "货架个数")
    @NotNull(message = "{NotNull.SysWarehousePositionUpsertBatchVo.number}")
    @Range(min = 1, max = 50, message = "{Range.SysWarehousePositionUpsertBatchVo.number}")
    private Integer number;

}
