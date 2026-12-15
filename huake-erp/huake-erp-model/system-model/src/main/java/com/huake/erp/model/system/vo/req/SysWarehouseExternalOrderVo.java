package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.system.entity.SysWarehouse;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 订单查询数据
 *
 * @author heyangyang
 * @since 2023-04-11
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysWarehouseExternalOrderVo", description = "SysWarehouseExternalOrderVo")
public class SysWarehouseExternalOrderVo extends SysWarehouse {

    private static final long serialVersionUID = -7123420228044456576L;

    /**
     * 仓库类型 1-标准 2-赠品 3-次品 4-直发仓库
     */
    @ApiModelProperty("仓库类型列表 1-标准 2-赠品 3-次品 4-直发仓库")
    private List<Integer> warehouseTypeList;

}
