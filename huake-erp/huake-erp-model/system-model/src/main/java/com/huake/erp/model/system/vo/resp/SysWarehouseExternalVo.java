package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysWarehouse;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 仓位列表左侧展示用到的数据
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysWarehouseExternalVo", description = "仓位列表左侧展示用到的数据")
public class SysWarehouseExternalVo extends SysWarehouse {

    private static final long serialVersionUID = -4827561725560165794L;

    /**
     * 区域信息集合
     */
    @ApiModelProperty("区域信息")
    List<SysWarehouseAreaExternalVo> warehouseAreaExternals;

}
