package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysWarehouseArea;
import com.huake.erp.model.system.entity.SysWarehouseShelf;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 仓位数据获取区域信息
 *
 * @author heyangyang
 * @since 2023-04-03
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysWarehouseAreaExternalVo", description = "仓位数据获取区域信息")
public class SysWarehouseAreaExternalVo extends SysWarehouseArea implements Serializable {

    @ApiModelProperty("货架信息")
    private List<SysWarehouseShelf> warehouseShelves;

}
