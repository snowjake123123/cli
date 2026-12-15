package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.system.entity.SysWarehouseShelf;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 仓库货架新增/修改
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysWarehouseShelfUpsertVo", description = "SysWarehouseShelfUpsertVo对象")
public class SysWarehouseShelfUpsertVo implements Serializable {

    /**
     * 仓库id
     */
    @ApiModelProperty(value = "仓库区域id")
    @NotNull(message = "{NotNull.SysWarehouseShelfUpsertVo.warehouseAreaId}")
    private Long warehouseAreaId;

    /**
     * 仓库货架信息
     */
    @Valid
    @Size(min = 1, message = "{Size.SysWarehouseShelfUpsertVo.warehouseShelves}")
    @ApiModelProperty(value = "仓库货架信息")
    private List<SysWarehouseShelf> warehouseShelves;

}
