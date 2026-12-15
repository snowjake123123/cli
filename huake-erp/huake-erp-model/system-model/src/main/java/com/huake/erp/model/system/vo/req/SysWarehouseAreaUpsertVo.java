package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.system.entity.SysWarehouseArea;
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
 * 新增/修改仓库区域
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SysWarehouseAreaUpsertVo", description = "SysWarehouseAreaUpsertVo")
public class SysWarehouseAreaUpsertVo implements Serializable {

    /**
     * 仓库id
     */
    @ApiModelProperty(value = "仓库id")
    @NotNull(message = "{NotNull.SysWarehouseAreaUpsertVo.warehouseId}")
    private Long warehouseId;

    /**
     * 仓库区域集合
     */
    @Valid
    @ApiModelProperty(value = "仓库区域集合")
    @Size(min = 1, message = "{Size.SysWarehouseAreaUpsertVo.warehouseAreas}")
    private List<SysWarehouseArea> warehouseAreas;

}
