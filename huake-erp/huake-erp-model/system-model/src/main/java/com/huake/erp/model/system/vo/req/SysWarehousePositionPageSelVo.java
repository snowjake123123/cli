package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * 仓位条件查询
 *
 * @author heyangyang
 * @since 2022-11-24
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysWarehousePositionPageSelVo", description = "SysWarehousePositionPageSelVo")
public class SysWarehousePositionPageSelVo extends PageVO {

    /**
     * 仓位id
     */
    @ApiModelProperty("仓位id")
    private Long id;

    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private Long warehouseId;

    /**
     * 仓库区域id
     */
    @ApiModelProperty("仓库区域id")
    private Long warehouseAreaId;


    /**
     * 仓库货架id
     */
    @ApiModelProperty("仓库货架id")
    private Long warehouseShelfId;


    /**
     * 是否启用 0 启用 1 禁用
     */
    @ApiModelProperty("是否启用 0 启用 1 禁用")
    private Byte status;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

}
