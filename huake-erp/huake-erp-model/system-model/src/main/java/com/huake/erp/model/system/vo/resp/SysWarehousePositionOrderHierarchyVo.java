package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 根据仓库货架id获取仓位信息
 *
 * @author heyangyang
 * @since 2023-04-03
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysWarehousePositionOrderHierarchyVo", description = "SysWarehousePositionOrderHierarchyVo对象")
public class SysWarehousePositionOrderHierarchyVo implements Serializable {

    /**
     * 层级
     */
    @ApiModelProperty("层级")
    private Integer layer;

    /**
     * 仓位信息
     */
    @ApiModelProperty("仓位编码信息")
    private List<SysWarehousePositionCodeVo> warehousePositions;
}
